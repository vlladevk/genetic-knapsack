# mkp-metaheuristics

Genetic algorithm and ant colony optimization for the **multidimensional knapsack
problem** (MKP, *wielowymiarowy problem plecakowy*), written without external libraries.
Course: *Techniki inteligencji obliczeniowej*, PWr.

- **Task 1** (tag `zadanie-1`): basic GA, see [Task 1](#task-1-experiments).
- **Task 2** (branch `zadanie-2`): elitism, two more selections, two more crossovers,
  inversion mutation, and research on the best combination, see
  [Task 2](#task-2-extended-genetic-algorithm).
- **Task 3** (branch `zadanie-3`): the same problem solved by an ant colony (MAX-MIN Ant
  System), tuning of its parameters and a comparison with the GA, see
  [Task 3](#task-3-ant-colony-vs-genetic-algorithm).

## Problem

Choose items with the highest total value so that for **every** constraint
(weight, volume, ...) the total weight does not exceed its capacity.
Data: OR-Library, see [`data/README.md`](data/README.md).

## Algorithm

| Element | Choice |
|---|---|
| Chromosome | binary, gene `j` = item `j` taken |
| Fitness | total value − ρ · total excess weight (linear penalty), ρ = max value / weight |
| Selection | tournament (k = 2); task 2: roulette, rank |
| Crossover | one-point, probability `pc` per pair; task 2: two-point, uniform |
| Mutation | bit-flip, probability `pm` per gene; task 2: inversion, probability per chromosome |
| Replacement | children replace the population; task 2: the `e` best parents survive (elitism) |
| Stop condition | fixed number of generations |

The answer of a run is the best **feasible** solution found in any generation.

## Code

```
pl.pwr.tio.mkp
├── genetic/     Chromosome, Individual, Codec, Problem           (independent of the knapsack)
├── selector/    Selector, TournamentSelector, RouletteSelector, RankSelector, Wheel
├── operator/    GeneticOperator, Crossover, SinglePointCrossover, TwoPointCrossover,
│                UniformCrossover, BitFlipMutator, InversionMutator
├── engine/      Engine (main loop, elitism, stream of generations), EvolutionResult
├── knapsack/    Item, KnapsackInstance, CsvInstanceReader, KnapsackCodec,
│                KnapsackProblem, Penalty, LinearPenalty, DeathPenalty
├── colony/      Task, Partial, Ant, Roulette, Pheromone, Reinforcement, AntColony,
│                Iteration, Solution, ColonySettings     (independent of the knapsack)
├── knapsack/    + KnapsackTask: the knapsack as seen by the ants
├── experiment/  ExperimentPlan (task 1), TaskTwoPlan (task 2), RunConfig,
│                SelectionType, CrossoverType, MutationType, ExperimentRunner,
│                SummaryTable, Plots; TaskThreePlan, TaskThreeRunner, ColonyConfig (task 3)
└── Main
```

## Running

Requirements: Java 21, Maven, Python 3 with `pip install -r scripts/requirements.txt`.
(`pulp` is needed only for `scripts/exact.py`.)

```
mvn package
java -cp target/classes pl.pwr.tio.mkp.Main
```

or run `Main` from the IDE (working directory = project root).

`Main` solves the toy example, runs the experiments of task 3 on `mknap1-6` (n = 50, m = 5)
and `mknapcb1-0` (n = 100, m = 5) and calls `scripts/plots3.py`. Results go to
`results/zadanie-3/`: `tuning/<instance>/` and `final/<instance>/` (`history.csv`,
`runs.csv`), `summary.md` and `plots/01_*.png` … `07_*.png`, numbered in the order of the
presentation. About 12 minutes for 900 runs (12 threads).

`--zadanie-2` runs the experiments of task 2 instead (`results/zadanie-2/`,
`scripts/plots2.py`, about 2 minutes); `--zadanie-1` those of task 1 (`results/`,
`scripts/plots.py`).

Then all plots open in one window (arrow keys switch between them); the program ends
when the window is closed.

Options: `--no-plots` skips Python; `-Dpython=python3` sets the Python command.

## Task 1: experiments

Base configuration: P = 30, G = 1000, tournament 2, pc = 0.9, pm = 1/n, linear penalty.

| Series | Changed parameter |
|---|---|
| A | pc ∈ {0, 0.5, 0.7, 0.9, 1} |
| B | pm ∈ {0, 0.5, 1, 2, 5, 10} / n |
| C | P ∈ {10, 30, 50} |
| D | linear penalty vs death penalty |

All 16 configurations are listed one per line in
[`ExperimentPlan.java`](src/main/java/pl/pwr/tio/mkp/experiment/ExperimentPlan.java).

## Task 1: results

Gap = (optimum − mean best value of 10 runs) / optimum. No configuration reached the
optimum in any run.

| Series | Best setting | Gap, `mknap1-6` (n = 50) | Gap, `mknapcb1-0` (n = 100) |
|---|---|---|---|
| base | P = 30, pc = 0.9, pm = 1/n | 0.91 % | 9.19 % |
| A: crossover | pc = 0.9 | 0.91 % | 9.19 % |
| B: mutation | pm = 1/n (n = 50), 0.5/n (n = 100) | 0.91 % | 5.50 % |
| C: population | P = 50 | 0.60 % | 8.09 % |
| D: penalty | linear | 0.91 % | 9.19 % (death: no feasible solution) |

![Convergence for different mutation probabilities](docs/images/convergence-pm.png)

![Best value of each run for different population sizes](docs/images/boxplot-population.png)

![Share of feasible individuals, linear vs death penalty](docs/images/feasible-share.png)

The plots are for `mknapcb1-0`; all plots and full tables are written to `results/` by `Main`.

Conclusions:

- **Mutation matters most.** Without mutation (pm = 0) the population converges in a few
  generations (gap 7.1 % and 27.7 %, only 1 of 10 runs feasible on `mknapcb1-0`).
  Too much mutation turns the search into a random walk (pm = 10/n: gap 4.6 % and 26.8 %).
  On the larger instance pm = 0.5/n is clearly better than the usual 1/n.
- **Crossover probability matters little.** All values of pc give similar results
  (gap 0.9–1.1 % and 9.2–10.2 %); no crossover at all is the worst on `mknapcb1-0`.
- **Larger population helps.** P = 10 → 50 lowers the gap from 2.7 % to 0.6 % and from
  13.0 % to 8.1 %, at the cost of more fitness evaluations.
- **Linear penalty beats death penalty.** On `mknapcb1-0` the random initial population has
  no feasible individual; the death penalty gives all of them the same fitness, so selection
  has no direction and no feasible solution is ever found. The linear penalty lets the
  population move from infeasible to feasible solutions (about 60 % feasible after
  ~40 generations).
- The basic GA (no elitism, no repair, no local search) gets within 1 % of the optimum
  for n = 50, but stays 5–9 % below it for n = 100.

Tests: `mvn test`.

## Task 2: extended genetic algorithm

### What was added

| Element | Class | PR |
|---|---|---|
| Elitism: the `e` best parents replace the `e` worst children | `Engine` | [#1](../../pull/1) |
| Roulette selection: chance ∝ fitness − min (fitness can be negative because of the penalty) | `RouletteSelector` | [#2](../../pull/2) |
| Rank selection: linear ranking, pressure s = 2, chance depends only on the place | `RankSelector` | [#2](../../pull/2) |
| Two-point crossover: swap the middle part | `TwoPointCrossover` | [#3](../../pull/3) |
| Uniform crossover: every gene from a random parent | `UniformCrossover` | [#3](../../pull/3) |
| Inversion: reverse a random segment, the number of taken items in it stays the same | `InversionMutator` | [#4](../../pull/4) |
| Choice of methods per configuration, diversity of the population | `RunConfig`, `EvolutionResult.diversity` | [#5](../../pull/5) |
| Experiments E–H, plots | `TaskTwoPlan`, `scripts/plots2.py` | [#6](../../pull/6) |
| Tuning, final comparison, significance tests | `TaskTwoPlan`, `scripts/plots2.py` | [#7](../../pull/7) |

The engine did not change except for elitism: a new method is a new class implementing
`Selector` or `GeneticOperator`. All changes since task 1:
[`zadanie-1...zadanie-2`](../../compare/zadanie-1...zadanie-2).

### Experiments

Base = task 1: P = 30, G = 1000, tournament, no elites, one-point crossover pc = 0.9,
bit-flip pm = 1/n, linear penalty. 10 runs per configuration. In series E–I every
configuration has the same budget of 30 030 fitness evaluations, so the x axis of the
convergence plots is the number of evaluations.

| Series | What changes |
|---|---|
| E | selection (tournament, roulette, rank) × elitism (0 or 1 elite) |
| F | crossover (none, one-point, two-point, uniform; pc of uniform) |
| G | mutation (bit-flip, inversion p = 0.1 / 0.3 / 0.6, both) |
| H | all 54 combinations: 3 selections × 2 elitism × 3 crossovers × 3 mutations |
| I | parameters of the winner of H: number of elites, pm, pc (table only) |
| J | three ways to choose the best combination, about 50 000 evaluations |
| Z | final: the chosen combination vs task 1, equal budget of about 50 000 evaluations |

Series J, the candidates and why each of them:

| Candidate | Methods | Why |
|---|---|---|
| A | tournament + 1 elite, one-point, inversion p = 0.3 | the winner of each of E, F, G taken one by one (n = 100) |
| B | tournament + 1 elite, two-point, bit-flip pm = 1/n | the best cell of the heatmap H on n = 100 |
| C | rank + 1 elite, uniform, bit-flip pm = 1/n | the best cell of the heatmap H on n = 50 |

All three use pc = 0.9 and P = 30, G = 1667; e = 1 and pm = 1/n were the best in series I.

Measures: gap = (optimum − mean best value) / optimum, std, best run, generation of the
best value, diversity of the population (mean Hamming distance between two individuals,
% of genes) and the Mann–Whitney U test (p < 0.05 = the difference is larger than the
random spread of 10 runs). Full tables: `results/zadanie-2/<instance>/summary.md`.

### Results

Gap, % (mean of 10 runs), `mknap1-6` (n = 50) / `mknapcb1-0` (n = 100):

| Series | Configuration | n = 50 | n = 100 |
|---|---|---|---|
| E | tournament / + elite | 0.91 / **0.69** | 9.19 / **4.59** |
| E | roulette / + elite | 3.45 / 0.88 | 15.48 / 9.55 |
| E | rank / + elite | 0.94 / 0.75 | 9.44 / 4.68 |
| F | no crossover / one-point / two-point / uniform | 0.98 / 0.91 / 0.79 / 2.73 | 10.23 / 9.19 / 9.36 / 9.42 |
| G | bit-flip / inversion p=0.3 / both | 0.91 / 2.29 / 1.93 | 9.19 / 8.68 / 13.46 |
| H | best combination | 0.50 (rank + elite, uniform, bit-flip) | 4.46 (tournament + elite, two-point, bit-flip) |
| J | A: tournament + elite, one-point, inversion 0.3 | 2.13 | 10.36 |
| J | **B: tournament + elite, two-point, bit-flip 1/n** | 0.55 | **3.31** |
| J | C: rank + elite, uniform, bit-flip 1/n | **0.32** | 4.45 |
| Z | best of task 1 (equal budget) | 0.60 (P = 50) | 4.60 (pm = 0.5/n) |
| Z | **task 2 = B: tournament + 1 elite, two-point, bit-flip 1/n, pc 0.9, P = 30** | **0.55** | **3.31** |

![Every combination of series H](docs/images/zadanie-2/heatmap_all.png)

![Convergence for every selection, with and without elitism](docs/images/zadanie-2/convergence_E-selection.png)

![Diversity of the population for every selection](docs/images/zadanie-2/diversity_E-selection.png)

![Convergence of the mutation operators](docs/images/zadanie-2/convergence_G-mutation.png)

![Three ways to choose the best combination](docs/images/zadanie-2/convergence_J-approaches.png)

![Final comparison with task 1](docs/images/zadanie-2/convergence_Z-final.png)

The plots are for `mknapcb1-0`; all plots are written to `results/zadanie-2/` by `Main`.

Conclusions:

- **Elitism matters most.** One elite halves the gap on n = 100 for every selection
  (9.19 → 4.59 % for tournament, p = 0.0002). Without it the best individual is often
  destroyed by mutation and its genes are lost. On n = 50 the effect is smaller and
  significant only for roulette.
- **Tournament ≈ rank, roulette is the worst.** Tournament and rank depend only on the
  order of individuals and give the same results (p = 0.38). Roulette depends on the
  values: with the penalty, one bad individual makes all the others almost equal, so the
  pressure is weak. Its population stays the most diverse (~20 % of genes vs ~15 %) and the
  gap is the largest (15.5 %). Elitism helps roulette the most.
- **The type of crossover hardly matters**, as pc in task 1. The expected advantage of
  uniform crossover (the order of items is arbitrary) did not appear: on n = 100 the three
  operators differ by 0.2 percentage points, on n = 50 uniform crossover had one very bad
  run. The diversity plot shows why crossover has little to work with: after about
  1 000 evaluations two individuals differ in only ~15 % of genes.
- **Bit-flip is the best mutation.** Inversion alone keeps the number of taken items in
  the segment, so it cannot add or remove items; it is better than bit-flip only on n = 100
  with p = 0.3. Both together mutate too much (diversity ~27 %) and are worse than each
  alone, the same effect as a too large pm in task 1.
- **The best methods taken one by one are not the best together.** Winners of E, F and G
  on n = 100 (tournament + elite, one-point, inversion p = 0.3) are only 31st of 54 in
  series H (11.36 %): inversion does not work well with elitism. So the factors interact
  and the full series H is needed. The best combinations differ only within the random
  spread (p = 0.97 for the top two).
- **Tuning (series I).** One elite is best: e = 5 lowers the diversity to 3 % and the gap
  grows to 5.16 %. With elitism pm = 1/n is better than 0.5/n (4.46 vs 5.14 %), while
  without elitism (task 1) 0.5/n was better: the elite keeps the best individual, so more
  mutation can be afforded. pc changes little.
- **Choice of the best combination (series J).** Taking the winner of every single-factor
  series (A) is the worst approach: 10.36 % on n = 100, worse than B and C (p = 0.0002).
  B and C both come from the heatmap; C is better on n = 50 (0.32 vs 0.55 %, but
  p = 0.10, not significant), B is better on n = 100 (3.31 vs 4.45 %, p = 0.014). So **B is
  chosen**: it is significantly better on the larger, harder instance and as good as C on
  the smaller one.
- **Task 2 vs task 1.** With the same budget of 50 000 evaluations the task 2 algorithm is
  better than every configuration of task 1 on n = 100 (3.31 % vs 4.60 %, p = 0.013) and
  as good as the best one on n = 50 (0.55 % vs 0.60 %, not significant). Its best run is
  1.6 % (n = 100) and 0.08 % (n = 50) from the optimum, but the optimum itself was still
  not reached.

## Task 3: ant colony vs genetic algorithm

### Method: MAX-MIN Ant System

An ant builds a knapsack item by item. From the items that still fit into **every**
constraint it picks one with the roulette, with the chance

  p_j ~ τ_j^α · η_j^β

- **τ_j, pheromone**: memory of the colony, how often item j was in good knapsacks
  (an array of n numbers, `Pheromone`);
- **η_j, desirability**: value / relative weight, relative weight = Σ_i w_ij / C_i, the
  share of the knapsack the item takes (`KnapsackTask`);
- α and β: how much the ant trusts the memory and the desirability.

The ant stops when nothing fits, so **every knapsack is feasible** and full: no penalty is
needed (the GA needs one because crossover and mutation change bits blindly).

After every iteration of k ants: **evaporation** τ_j ← (1 − ρ) τ_j for every item, then
**reinforcement** τ_j ← τ_j + 1 for the items of the best knapsack of the iteration. As in
MAX-MIN Ant System (Stützle, Hoos 2000) every τ stays between τ_min and τ_max = 1 / ρ (the
level where evaporation equals the deposit) and starts at τ_max, so the first iterations
explore and no item is ever forgotten for good. The answer is the best knapsack of all
iterations.

The package `colony/` knows nothing about the knapsack: it sees only parts 0..n−1, their
desirability and whether a part can be added (`Task`, `Partial`). The knapsack plugs in
through `KnapsackTask`, as it plugs into the GA through `KnapsackProblem`.

| What | Class | PR |
|---|---|---|
| Ant colony, knapsack for the ants, tests on the toy example | `colony/`, `KnapsackTask` | [#11](../../pull/11) |
| Experiments, plots, statistical tests | `TaskThreePlan`, `TaskThreeRunner`, `scripts/plots3.py` | [#12](../../pull/12) |
| This report, [statistics](docs/statistics.md) | | [#13](../../pull/13) |

All changes since task 2: [`zadanie-2...zadanie-3`](../../compare/zadanie-2...zadanie-3).

### Experiments

Every run has the budget of the final series of task 2: **50 040 knapsacks built**
(fitness evaluations), so iterations = 50 040 / k. Base: k = 20, α = 1, β = 2, ρ = 0.1,
τ_min = τ_max / 100, the best ant of the iteration reinforces.

| Series | What changes (10 runs each) |
|---|---|
| K | number of ants k ∈ {10, 20, 30, 60} |
| A | α ∈ {0, 0.5, 1, 2} |
| B | β ∈ {0, 1, 2, 5} |
| R | evaporation ρ ∈ {0.02, 0.05, 0.1, 0.2} |
| M | τ_min / τ_max ∈ {0, 0.001, 0.01, 0.1} |
| D | who reinforces: best of the iteration, best so far, 3 best of the iteration (3/6, 2/6, 1/6) |
| G | every combination of α ∈ {0.5, 1}, β ∈ {1, 2}, k ∈ {20, 30}, best of the iteration / so far |
| Z | final: the best of G vs the GA of task 2 (tournament + elite, two-point, bit-flip 1/n, P = 30), **30 runs each** |

Why series G: the two instances preferred different values of α, β, k and D, and task 2
showed that the best values taken one at a time need not be the best together.
The winner of G is the combination with the lowest mean gap of the two instances.

How the winner of the final is decided (Mann–Whitney U test, A₁₂, Holm correction, why not
a t-test, what H₀ and H₁ are): [`docs/statistics.md`](docs/statistics.md).

### Results of the tuning

Gap, % (mean of 10 runs), `mknap1-6` (n = 50) / `mknapcb1-0` (n = 100); base in bold:

| Series | Values | n = 50 | n = 100 |
|---|---|---|---|
| K: ants | 10 / **20** / 30 / 60 | 0.35 / **0.31** / 0.17 / 0.17 | 0.21 / **0.14** / 0.25 / 0.22 |
| A: α | 0 / 0.5 / **1** / 2 | 0.41 / 0.18 / **0.31** / 0.43 | 6.81 / 2.32 / **0.14** / 0.83 |
| B: β | 0 / 1 / **2** / 5 | 0.49 / 0.19 / **0.31** / 0.66 | 1.15 / 0.29 / **0.14** / 0.26 |
| R: ρ | 0.02 / 0.05 / **0.1** / 0.2 | 0.24 / 0.27 / **0.31** / 0.20 | 0.21 / 0.16 / **0.14** / 0.25 |
| M: τ_min / τ_max | 0 / 0.001 / **0.01** / 0.1 | 0.43 / 0.42 / **0.31** / 0.27 | 0.25 / 0.30 / **0.14** / 1.36 |
| D: reinforces | **iteration best** / best so far / ranked | **0.31** / 0.08 / 0.44 | **0.14** / 0.55 / 0.22 |
| G: best combination | α = 1, β = 1, k = 30, iteration best | 0.10 | 0.23 |

![Tuning of the ant colony, n = 100](docs/images/zadanie-3/01_tuning_mknapcb1-0.png)

The values were **not** taken as the best of every panel one by one: task 2 showed that the
best values of single factors need not be the best together. Trying every combination of
all six parameters is not practical either: 4⁵ · 3 = 3 072 configurations, 61 440 runs
with 10 runs on 2 instances, about 6 hours on 12 threads, and with so many comparisons
some configuration would win by chance (overfitting to two instances and ten seeds).

So the tuning has two steps, the usual screening-then-design approach:

1. **Screening (K–D):** one parameter at a time around the base, to see which parameters
   matter. Range of the mean gap within each series:

   | Parameter | n = 50 | n = 100 |
   |---|---|---|
   | α | 0.25 | **6.67** |
   | β | 0.47 | **1.01** |
   | τ_min / τ_max | 0.16 | 1.22 (only the clearly bad 0.1; 0–0.01 within 0.16) |
   | who reinforces | 0.36 | 0.41 |
   | k | 0.18 | 0.11 |
   | ρ | 0.11 | **0.11** |

2. **Combinations (G):** every combination of the parameters that either matter most (α,
   β, who reinforces) or on which the two instances preferred different values (k), two
   values each: 16 configurations. ρ has the smallest effect on both instances, so it
   stays at the base 0.1; τ_min stays at 0.01, the best value on n = 100 and within the
   spread of 10 runs on n = 50 (0.31 % vs 0.27 % for 0.1, which fails on n = 100). That
   ρ and τ_min were not tried together with the final α, β and k is a limitation: an
   interaction there is possible but, by the screening, small.

![Series G: every combination of alpha, beta, k and who reinforces](docs/images/zadanie-3/03_tuning_grid.png)

"Best so far" (columns 1 and 3) wins almost every cell on n = 50 and loses almost every
cell on n = 100: the small instance rewards greed, the large one punishes it. α = 0.5
(the two upper rows) is good on n = 50 and bad on n = 100 (1.2–4.2 %): too weak learning for
the larger search space. The best cell of n = 50 (0.03 %) is 2.28 % on n = 100, and the best
cell of n = 100 (0.14 %) is the worst on n = 50 (0.31 %). The final uses the cell with the
lowest mean of both (red frame): α = 1, β = 1, k = 30, the best ant of the iteration.

- **Pheromone matters most (α).** With α = 0 the ants do not learn: every iteration is a
  new random greedy construction, 6.8 % on n = 100. With α = 2 they learn too fast: the
  colony finds its best knapsack after ~8 000 solutions and stays there (0.83 %). α = 1
  balances the two.
- **Desirability is needed (β).** With β = 0 the first ants choose almost at random and the
  colony needs many iterations to find the good items (1.15 %). β = 5 is nearly greedy:
  the best start of all, but little exploration later. β = 1–2 is best.
- **The floor τ_min protects from stagnation.** Without it (0 or 0.001) the colony finds its
  best value early (after ~1 000–2 400 solutions on n = 50) and then stops improving: the
  unused items are forgotten. A too high floor (0.1) keeps choosing bad items and does not
  converge on n = 100 (1.36 %).
- **Best so far is greedy.** On n = 50 all 10 runs with "best so far" ended in the same
  knapsack (std 0, gap 0.08 %), on n = 100 it gets stuck (0.55 %). The best ant of the
  iteration changes from iteration to iteration and keeps the search moving.
- **k and ρ matter less**: all values within 0.14–0.35 %, mostly within the random spread
  of 10 runs. They trade the number of iterations against the number of ants per
  iteration and the speed of learning.
- **The instances disagree**, as in task 2: the smaller one likes less pheromone and a
  greedier reinforcement, the larger one the opposite. Series G picks
  α = 1, β = 1, k = 30, iteration best.

### Final: ant colony vs genetic algorithm

30 runs each, budget 50 040, the same instances and seeds 1..30:

| Instance | Method | Mean gap, % | Median | Best run | Worst run | Std of the value |
|---|---|---|---|---|---|---|
| n = 50 | **ACO** | **0.14** | 0.14 | 0 (optimum, 1 run) | 0.54 | 14.6 |
| n = 50 | GA | 0.80 | 0.57 | 0 (optimum, 3 runs) | 8.62 | 250.7 |
| n = 100 | **ACO** | **0.24** | 0.28 | 0.16 | 0.32 | 13.2 |
| n = 100 | GA | 3.90 | 3.77 | 1.72 | 7.38 | 298.7 |

| Instance | Shapiro–Wilk p (ACO / GA) | Mann–Whitney p | Holm p | A₁₂ |
|---|---|---|---|---|
| n = 50 | < 0.0001 / < 0.0001 | 0.000016 | 0.000016 | 0.82 (large) |
| n = 100 | < 0.0001 / 0.20 | < 10⁻⁶ | < 10⁻⁶ | 1.00 (large) |

![ACO vs GA, n = 100](docs/images/zadanie-3/04_final_mknapcb1-0.png)

![ACO vs GA, n = 50](docs/images/zadanie-3/05_final_mknap1-6.png)

![Diversity of ACO and GA, n = 100](docs/images/zadanie-3/06_diversity_mknapcb1-0.png)

![Diversity of ACO and GA, n = 50](docs/images/zadanie-3/07_diversity_mknap1-6.png)

**The ant colony is better on both instances.** The difference is significant after the
Holm correction. On n = 100 **every** run of ACO is better than **every** run of GA
(A₁₂ = 1.00, U = 900 of 900 pairs): 0.24 % vs 3.90 %, 16 times closer to the optimum.
On n = 50 a run of ACO is better than a run of GA in 82 % of the pairs.

Normality is rejected by Shapiro–Wilk in three of the four samples, so the comparison uses
the Mann–Whitney U test and not the t-test (see [statistics](docs/statistics.md)).

The GA of task 2 has here 3.90 % on n = 100, not 3.31 % as in task 2. Its seeds 1..10 give
exactly 3.31 % again (the code did not change); seeds 11..30 are less lucky. With 10 runs
the estimate of task 2 was too optimistic, one more reason for 30 runs.

### Why the ant colony is better

- **Constraints.** Every knapsack of an ant is feasible and full. The GA works with
  infeasible chromosomes: on n = 100 it needs ~600 evaluations before every run has even
  one feasible solution, and the penalty, not the value, steers that part of the search.
- **Knowledge of the problem.** η tells the ants from the first iteration which items are
  worth their weight; the GA starts from random bits and learns this only through
  selection. The first knapsacks of the colony are about 15 % below the optimum, the
  first feasible ones of the GA about 23 %.
- **What is remembered.** The GA keeps 30 knapsacks; a good item survives only inside
  them and crossover mixes whole blocks of genes. The colony keeps one number per item,
  learned from all knapsacks of all iterations, and builds every new knapsack from
  scratch: a statistical model of a good knapsack, not a set of examples.
- **When diversity is lost.** Diversity = mean share of items in which two solutions of
  one generation / iteration differ. What matters is not how much of it is left at the
  end, but **when** it is lost:
  - the GA loses it **at once**, through selection: from 50 % (random bits) to ~15 % within
    the first ~500–1 000 evaluations, on n = 100 before every run has even one feasible
    solution. After that crossover has little to mix and mutation does the search alone;
  - the colony loses it **later**, through pheromone: all τ start at τ_max, so for the
    first ~300–400 knapsacks the ants choose by η only (~35 %, not 50 %: η already makes
    them prefer the same good items). τ changes by the share ρ per iteration, so the
    good and the bad items separate only after ~1/ρ iterations (an unused item falls
    from τ_max to τ_max / 10 after ~22 iterations, ~660 knapsacks with k = 30); this is
    where diversity falls and where the gap falls fastest. Series R shows it: a larger ρ
    moves both earlier.

  At the end the instances differ. On **n = 50** the colony **converges**: two ants differ
  in ~4 % of the items (~2 items), less than the GA (~14 %, ~7 items), and the knapsack
  it converged to is 0.14 % from the optimum. On **n = 100** it does not finish
  converging: ~13 % (~13 items) vs ~10 % of the GA, because near the optimum there are
  several almost equally good knapsacks and the best ant of the iteration switches between
  them. So more diversity at the end is not better in itself: the GA keeps ~10–14 %, but
  it is noise of mutation around a worse place.
- **Stability.** The spread of the GA (std 250–300) is 20 times larger than that of the
  colony (13–15). The GA can find the optimum by luck (3 of 30 runs on n = 50), but it
  also has very bad runs (8.6 %); the colony gives almost the same knapsack in every run.

Limits of the comparison:

- It is not a comparison of "ants" and "genes" in general. The colony uses knowledge of
  the problem (η) and builds only feasible solutions; the GA of tasks 1–2 has neither.
  A GA with a repair operator and a greedy start (Chu, Beasley 1998) is one of the best
  known methods for the MKP and would be much closer.
- Equal budget of evaluations, not equal time: an ant does more work than one evaluation
  of a chromosome (at every step it checks which items still fit). A run of the colony
  takes ~3–6 s, a run of the GA well under a second.
- Two instances, 10 runs in the tuning: the tuned parameters may be a little overfitted.
  On n = 100 the base configuration alone was as good (0.14 % in the tuning); the choice
  in G was made for both instances together.
- The colony did not reach the optimum on n = 100 in any of the 30 final runs either; it
  stops 0.16–0.32 % below it. A local search after each iteration (the usual next step
  of ACO) would be the way to close this gap.

## License

[MIT](LICENSE)
