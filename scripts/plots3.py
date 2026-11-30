"""Plots and tables for the experiments of task 3 (ant colony vs genetic algorithm).

Usage: python scripts/plots3.py <results-dir> [--no-show]

<results-dir> is results/zadanie-3 with tuning/<instance>/ and final/<instance>/, each with
history.csv and runs.csv. Writes:
  summary.md                          tables of every series and the statistical tests
  plots/, numbered in the order of the presentation (parameters, choice, comparison, why):
  01_tuning_mknapcb1-0.png, 02_tuning_mknap1-6.png
                                      mean gap to the optimum during the run, one panel per
                                      parameter of the ant colony (log-log)
  03_tuning_grid.png                  series G: mean gap of every combination of alpha, beta,
                                      k and who reinforces, per instance and both together
  04_final_mknapcb1-0.png, 05_final_mknap1-6.png
                                      ACO vs GA: convergence and the gap of every run
  06_diversity_mknapcb1-0.png, 07_diversity_mknap1-6.png
                                      ACO vs GA: how different the solutions are
The tests are explained in docs/statistics.md.

Then all plots are shown in one window (arrow keys switch between them).
--no-show only writes the files.
"""

import sys
from pathlib import Path

import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt  # noqa: E402
import numpy as np  # noqa: E402
import pandas as pd  # noqa: E402
from scipy.stats import mannwhitneyu, shapiro  # noqa: E402

from plots import INK, INK_SECONDARY, SERIES_COLORS, show, style  # noqa: E402
from plots2 import log_ticks, log_x_ticks, save  # noqa: E402

TUNING_TITLES = {
    "K-ants": "K: number of ants k",
    "A-alpha": "A: weight of pheromone alpha",
    "B-beta": "B: weight of desirability beta",
    "R-evaporation": "R: evaporation rho",
    "M-floor": "M: floor tau_min / tau_max",
    "D-reinforcement": "D: who reinforces",
    "G-grid": "G: every combination of alpha, beta, k and who reinforces",
}
BASE = {"K-ants": "k=20", "A-alpha": "alpha=1.0", "B-beta": "beta=2.0",
        "R-evaporation": "rho=0.1", "M-floor": "tau_min=tau_max*0.01",
        "D-reinforcement": "iteration best"}
# a gap of 0 (optimum found) cannot be drawn on a logarithmic axis
GAP_FLOOR = 0.01
ALPHA = 0.05
POINTS = 200
# file names in the order of the presentation; the larger instance first in every pair
ORDER = ["tuning_mknapcb1-0", "tuning_mknap1-6", "tuning_grid", "final_mknapcb1-0",
         "final_mknap1-6", "diversity_mknapcb1-0", "diversity_mknap1-6"]


def numbered(stem):
    """'final_mknap1-6' -> '05_final_mknap1-6.png'; unknown names go to the end."""
    position = ORDER.index(stem) + 1 if stem in ORDER else len(ORDER) + 1
    return f"{position:02d}_{stem}.png"


def gap(best, optimum):
    return 100 * (optimum - best) / optimum


def a12(first, second):
    """Vargha-Delaney A12: chance that a random run of the first is better (higher value)
    than a random run of the second; ties count half. 0.5 = no difference."""
    first = np.asarray(first)[:, None]
    second = np.asarray(second)[None, :]
    return float(((first > second).sum() + 0.5 * (first == second).sum())
                 / (first.size * second.size))


def magnitude(value):
    """Words of Vargha and Delaney (2000) for |A12 - 0.5|."""
    distance = abs(value - 0.5)
    if distance < 0.06:
        return "negligible"
    if distance < 0.14:
        return "small"
    if distance < 0.21:
        return "medium"
    return "large"


def holm(p_values):
    """Holm correction: the i-th smallest p-value is multiplied by (m - i), the result is
    kept non-decreasing and at most 1."""
    order = np.argsort(p_values)
    adjusted = np.empty(len(p_values))
    running = 0.0
    for rank, idx in enumerate(order):
        running = max(running, (len(p_values) - rank) * p_values[idx])
        adjusted[idx] = min(1.0, running)
    return adjusted


def stats(runs):
    rows = []
    for (series, label), group in runs.groupby(["series", "label"], sort=False):
        optimum = group["optimum"].iloc[0]
        best = group["best"]
        rows.append({
            "series": series, "label": label, "algorithm": group["algorithm"].iloc[0],
            "runs": len(group), "mean": best.mean(), "std": best.std(),
            "gap": gap(best.mean(), optimum), "median_gap": gap(best.median(), optimum),
            "best_gap": gap(best.max(), optimum), "worst_gap": gap(best.min(), optimum),
            "hits": int((best >= optimum - 1e-6).sum()),
            "found_at": group["found_at"].mean(),
        })
    return pd.DataFrame(rows)


def table(frame, columns, digits):
    lines = ["| " + " | ".join(columns) + " |", "|" + "---|" * len(columns)]
    for _, row in frame.iterrows():
        cells = []
        for col in columns:
            value = row[col]
            if isinstance(value, (float, np.floating)):
                cells.append(f"{value:.{digits.get(col, 1)}f}")
            else:
                cells.append(str(value))
        lines.append("| " + " | ".join(cells) + " |")
    return lines


def mean_gap(part, optimum):
    """Best gap so far of every seed, at POINTS evaluation counts (log spaced). Starts
    when every run has a feasible solution (the GA has none at first)."""
    curves = part.pivot_table(index="evaluations", columns="seed", values="best_ever",
                              dropna=False)
    curves = curves.ffill().dropna()
    grid = np.unique(np.geomspace(curves.index.min(), curves.index.max(), POINTS).astype(int))
    sampled = curves.reindex(curves.index.union(grid)).ffill().loc[grid]
    return grid, gap(sampled, optimum).clip(lower=GAP_FLOOR)


def optimum_tick(ax):
    """Runs that found the optimum (gap 0) are drawn at GAP_FLOOR; label that line."""
    ticks = [GAP_FLOOR] + [tick for tick in ax.get_yticks() if tick > GAP_FLOOR * 2]
    labels = ["0 (optimum)"] + [f"{tick:g}" for tick in ticks[1:]]
    ax.set_yticks(ticks, labels)


def tuning_plot(history, optimum, name, out):
    fig, axes = plt.subplots(2, 3, figsize=(16, 9), sharex=True, sharey=True)
    single = [item for item in TUNING_TITLES.items() if item[0] in BASE]
    for ax, (series, title) in zip(axes.flat, single):
        data = history[history["series"] == series]
        for idx, label in enumerate(dict.fromkeys(data["label"])):
            grid, gaps = mean_gap(data[data["label"] == label], optimum)
            base = label == BASE[series]
            ax.plot(grid, gaps.mean(axis=1), color=SERIES_COLORS[idx % len(SERIES_COLORS)],
                    linewidth=2.4 if base else 1.4, label=f"{label} (base)" if base else label)
        ax.set_xscale("log")
        ax.set_yscale("log")
        style(ax, title, "solutions built", "mean gap, %")
        ax.legend(fontsize=8, frameon=False)
    for ax in axes.flat:
        log_ticks(ax, *ax.get_ylim())
        log_x_ticks(ax)
    fig.suptitle(f"{name}: tuning of the ant colony, 10 runs each. In every panel only one "
                 f"parameter changes, the others stay at the base (thick line):\n"
                 f"k = 20 ants, alpha = 1, beta = 2, rho = 0.1, tau_min = tau_max / 100, "
                 f"the best ant of the iteration reinforces. Gap below {GAP_FLOOR} % is drawn "
                 f"at {GAP_FLOOR} %.", color=INK, x=0.01, ha="left")
    fig.tight_layout()
    save(fig, out / numbered(f"tuning_{name}"), dpi=120)


def grid_heatmap(ranking, out):
    """Series G as three heatmaps (n = 50, n = 100, mean of both): rows alpha x beta,
    columns k x who reinforces, colour and number = mean gap, %. The chosen one is framed."""
    columns = [name for name in ranking.columns if name not in ("label", "mean_gap", "rank")]
    panels = columns + ["mean_gap"]
    parsed = ranking["label"].str.extract(
        r"a=(?P<alpha>[\d.]+) b=(?P<beta>[\d.]+) k=(?P<k>\d+) (?P<who>.+)")
    data = pd.concat([parsed, ranking[panels]], axis=1)
    data["row"] = "alpha=" + data["alpha"] + ", beta=" + data["beta"]
    data["col"] = "k=" + data["k"] + "\n" + data["who"]
    rows = sorted(data["row"].unique())
    cols = sorted(data["col"].unique())
    winner = data.loc[data["mean_gap"].idxmin()]
    fig, axes = plt.subplots(1, len(panels), figsize=(6.2 * len(panels), 4.6))
    for ax, panel in zip(axes, panels):
        grid = data.pivot(index="row", columns="col", values=panel).loc[rows, cols]
        values = grid.to_numpy(dtype=float)
        image = ax.imshow(np.log10(values), cmap="viridis_r", aspect="auto")
        for i in range(len(rows)):
            for j in range(len(cols)):
                light = image.norm(np.log10(values[i, j])) > 0.55
                ax.text(j, i, f"{values[i, j]:.2f}", ha="center", va="center", fontsize=11,
                        color="white" if light else INK)
        ax.add_patch(plt.Rectangle((cols.index(winner["col"]) - 0.5,
                                    rows.index(winner["row"]) - 0.5), 1, 1, fill=False,
                                   edgecolor="#e34948", linewidth=3))
        ax.set_xticks(range(len(cols)), cols, fontsize=8)
        ax.set_yticks(range(len(rows)), rows, fontsize=9)
        title = "mean of both" if panel == "mean_gap" else panel
        ax.set_title(f"{title}: mean gap, %", loc="left", color=INK)
    fig.suptitle("Series G: every combination, 10 runs each; yellow = closer to the optimum, dark = further; "
                 "red frame = chosen for the final", color=INK, x=0.01, ha="left")
    fig.tight_layout()
    save(fig, out / numbered("tuning_grid"), dpi=120)


def final_plot(history, runs, optimum, name, out):
    fig, (left, right) = plt.subplots(1, 2, figsize=(14, 5.5),
                                      gridspec_kw={"width_ratios": [2.2, 1]})
    labels = list(dict.fromkeys(runs["label"]))
    for idx, label in enumerate(labels):
        color = SERIES_COLORS[idx]
        grid, gaps = mean_gap(history[history["label"] == label], optimum)
        left.plot(grid, gaps.mean(axis=1), color=color, linewidth=2, label=f"{label}: mean")
        left.fill_between(grid, gaps.quantile(0.25, axis=1), gaps.quantile(0.75, axis=1),
                          color=color, alpha=0.18, label=f"{label}: middle 50 % of runs")
        values = gap(runs[runs["label"] == label]["best"], optimum).clip(lower=GAP_FLOOR)
        jitter = np.random.default_rng(idx).uniform(-0.15, 0.15, len(values))
        right.scatter(np.full(len(values), idx) + jitter, values, color=color, alpha=0.6,
                      s=22, edgecolors="none")
        right.plot([idx - 0.25, idx + 0.25], [values.median()] * 2, color=INK, linewidth=2)
    left.set_xscale("log")
    left.set_yscale("log")
    style(left, "Best gap so far (30 runs; GA from the moment every run has a feasible "
                "solution)", "solutions built = fitness evaluations", "gap, %")
    log_ticks(left, *left.get_ylim())
    log_x_ticks(left)
    left.legend(fontsize=8, frameon=False)
    right.set_yscale("log")
    right.set_xticks(range(len(labels)), labels)
    right.set_xlim(-0.6, len(labels) - 0.4)
    style(right, "Gap at the end", "", "gap, % (dots = runs, line = median)")
    log_ticks(right, *right.get_ylim())
    optimum_tick(right)
    fig.suptitle(f"{name}: ant colony vs genetic algorithm, the same budget", color=INK,
                 x=0.01, ha="left")
    fig.tight_layout()
    save(fig, out / numbered(f"final_{name}"), dpi=120)


def diversity_plot(history, name, out):
    fig, ax = plt.subplots(figsize=(10, 5))
    for idx, label in enumerate(dict.fromkeys(history["label"])):
        part = history[history["label"] == label]
        mean = part.groupby("evaluations")["diversity"].mean() * 100
        ax.plot(mean.index, mean.values, color=SERIES_COLORS[idx], linewidth=1.6, label=label)
    ax.set_xscale("log")
    style(ax, f"{name}: diversity, mean Hamming distance between two solutions of one "
              f"iteration / generation", "solutions built", "% of items")
    log_x_ticks(ax)
    ax.legend(frameon=False)
    fig.tight_layout()
    save(fig, out / numbered(f"diversity_{name}"), dpi=120)


def final_tests(runs_by_instance):
    """ACO vs GA on every instance: Shapiro-Wilk (is a t-test allowed?), Mann-Whitney U
    (two-sided), A12, Holm over the instances."""
    rows = []
    for name, runs in runs_by_instance.items():
        aco = runs[runs["algorithm"] == "ACO"]["best"].to_numpy()
        ga = runs[runs["algorithm"] == "GA"]["best"].to_numpy()
        rows.append({
            "instance": name,
            "shapiro_aco": shapiro(aco).pvalue if np.ptp(aco) > 0 else np.nan,
            "shapiro_ga": shapiro(ga).pvalue if np.ptp(ga) > 0 else np.nan,
            "u": mannwhitneyu(aco, ga, alternative="two-sided").statistic,
            "p": mannwhitneyu(aco, ga, alternative="two-sided").pvalue,
            "a12": a12(aco, ga),
        })
    frame = pd.DataFrame(rows)
    frame["p_holm"] = holm(frame["p"].to_numpy())
    frame["significant"] = np.where(frame["p_holm"] < ALPHA, "yes", "no")
    frame["effect"] = [magnitude(value) for value in frame["a12"]]
    return frame


def tuning_tests(runs):
    """Every configuration vs the base of its series (Mann-Whitney U, A12). Only a hint:
    many tests, no correction (see docs/statistics.md)."""
    rows = []
    for series, base in BASE.items():
        part = runs[runs["series"] == series]
        reference = part[part["label"] == base]["best"].to_numpy()
        for label in dict.fromkeys(part["label"]):
            if label == base:
                continue
            other = part[part["label"] == label]["best"].to_numpy()
            p_value = 1.0
            if np.ptp(np.concatenate([other, reference])) > 0:
                p_value = mannwhitneyu(other, reference, alternative="two-sided").pvalue
            rows.append({"series": series, "label": label, "vs": base,
                         "p": p_value, "a12": a12(other, reference)})
    return pd.DataFrame(rows)


def main():
    args = [arg for arg in sys.argv[1:] if arg != "--no-show"]
    if len(args) != 1:
        print(__doc__)
        sys.exit(2)
    root = Path(args[0])
    out = root / "plots"
    out.mkdir(parents=True, exist_ok=True)
    for old in out.glob("*.png"):
        old.unlink()
    lines = ["# Task 3: ant colony vs genetic algorithm", "",
             "gap = (optimum - value) / optimum, %. Budget: 50 040 solutions per run.", ""]
    digits = {"gap": 3, "median_gap": 3, "best_gap": 3, "worst_gap": 3, "found_at": 0}
    columns = ["label", "runs", "mean", "std", "gap", "median_gap", "best_gap", "worst_gap",
               "hits", "found_at"]
    final_runs = {}
    grids = []
    for directory in sorted((root / "tuning").glob("*/runs.csv")):
        name = directory.parent.name
        runs = pd.read_csv(directory)
        history = pd.read_csv(directory.parent / "history.csv")
        optimum = runs["optimum"].iloc[0]
        frame = stats(runs)
        lines += [f"## Tuning, {name} (optimum {optimum:g}, 10 runs)", ""]
        for series in TUNING_TITLES:
            lines += [f"### {TUNING_TITLES[series]}", ""]
            lines += table(frame[frame["series"] == series], columns, digits) + [""]
        lines += ["### Every configuration vs the base of its series (hint only)", ""]
        lines += table(tuning_tests(runs), ["series", "label", "vs", "p", "a12"],
                       {"p": 4, "a12": 2}) + [""]
        tuning_plot(history, optimum, name, out)
        grids.append(gap(runs[runs["series"] == "G-grid"].groupby("label", sort=False)["best"]
                         .mean(), optimum).rename(name))
    if grids:
        ranking = pd.concat(grids, axis=1)
        ranking["mean_gap"] = ranking.mean(axis=1)
        ranking = ranking.sort_values("mean_gap").reset_index()
        ranking.insert(0, "rank", range(1, len(ranking) + 1))
        lines += ["## Series G: ranking by the mean gap of both instances, %", "",
                  "The first one goes to the final.", ""]
        lines += table(ranking, list(ranking.columns),
                       {col: 3 for col in ranking.columns}) + [""]
        grid_heatmap(ranking, out)
    for directory in sorted((root / "final").glob("*/runs.csv")):
        name = directory.parent.name
        runs = pd.read_csv(directory)
        history = pd.read_csv(directory.parent / "history.csv")
        optimum = runs["optimum"].iloc[0]
        final_runs[name] = runs
        lines += [f"## Final, {name} (optimum {optimum:g}, 30 runs)", ""]
        lines += table(stats(runs), columns, digits) + [""]
        final_plot(history, runs, optimum, name, out)
        diversity_plot(history, name, out)
    if final_runs:
        lines += ["## Final: statistical tests, ACO vs GA", "",
                  "Shapiro-Wilk p < 0.05: the values are not normal, so no t-test. "
                  "Mann-Whitney U, two-sided; p_holm: Holm correction over the instances; "
                  "a12: chance that a run of ACO is better than a run of GA.", ""]
        lines += table(final_tests(final_runs),
                       ["instance", "shapiro_aco", "shapiro_ga", "u", "p", "p_holm",
                        "significant", "a12", "effect"],
                       {"shapiro_aco": 4, "shapiro_ga": 4, "u": 0, "p": 6, "p_holm": 6,
                        "a12": 3}) + [""]
    (root / "summary.md").write_text("\n".join(lines), encoding="utf-8")
    print(f"summary and {len(list(out.glob('*.png')))} plots in {root}")
    if "--no-show" not in sys.argv:
        show(sorted(out.glob("*.png")))


if __name__ == "__main__":
    main()
