# Statistics: how "which method is better" is decided

Task 3 asks which method is better, the ant colony (ACO) or the genetic algorithm (GA).
Both are random: two runs with different seeds give different answers. This page explains
how the comparison is made and why. The numbers are computed by `scripts/plots3.py`
(table *Final: statistical tests* in `results/zadanie-3/summary.md`).

## 1. What is compared

Every algorithm is run **30 times** with seeds 1..30 on each instance. From every run one
number is taken: the value of the best knapsack found (or its gap to the optimum, which
orders the runs the same way). So for one instance there are two samples:

- ACO: x₁, …, x₃₀
- GA: y₁, …, y₃₀

The runs are **independent** (separate random generators) and the samples are **unpaired**:
seed 7 of ACO has nothing to do with seed 7 of GA.

Both get **the same budget**: 50 040 solutions built (fitness evaluations). For the GA that
is P = 30 individuals × 1 668 generations, for the colony k ants × 50 040 / k iterations.
Comparing by iterations would not be fair: one iteration of 60 ants does 60 times more
work than one generation of one individual.

Why 30 runs and not 10 as in tasks 1–2: with 10 runs only large differences can be seen.
30 is the usual minimum for comparing randomized algorithms (Arcuri, Briand 2011).

## 2. Why not Student's t-test

The t-test compares means and assumes that each sample comes from a **normal
distribution** (a bell curve). Here this assumption does not hold:

- the gap is **bounded by 0**: no run can be better than the optimum. When many runs are
  near the optimum, the distribution is squeezed against this wall and skewed;
- a run can get **stuck** far from the others (an outlier); one outlier moves the mean and
  the variance a lot;
- many runs can end with **exactly the same value** (the same good knapsack), which is not
  possible for a continuous normal variable.

This is checked with the **Shapiro–Wilk test** (H₀: the sample is normal). Its p-values are
in the table; p < 0.05 means normality is rejected.

## 3. The Mann–Whitney U test

Also called the Wilcoxon rank-sum test. It uses only the **order** of the values, not the
values themselves:

1. put all 60 results together and sort them; give them ranks 1..60;
2. if one method is really better, its runs take mostly the good ranks;
3. U counts, for all 30 × 30 = 900 pairs (one run of ACO, one run of GA), in how many pairs
   ACO is better (a tie counts ½).

It needs **no normality**, an outlier is just "the last rank", and ties are handled.
Implementation: `scipy.stats.mannwhitneyu`.

### Hypotheses

- **H₀ (null):** both methods give results from the same distribution. Then a random run of
  ACO is better than a random run of GA in half of the pairs: P(X > Y) = ½.
- **H₁ (alternative):** P(X > Y) ≠ ½, one method is systematically better.
- The test is **two-sided**: before the experiment it was not assumed which method wins.
- **Significance level α = 0.05.**

### What the p-value means

p = the probability of a difference **at least as large** as the observed one **if H₀ were
true**, that is, if both methods were equally good and the difference came only from the
seeds. p < 0.05 → H₀ is rejected, "the difference is significant".

The p-value is **not** the probability that H₀ is true, and it does **not** say how large
the difference is: with many runs even a tiny difference gets a small p.

## 4. Effect size: A₁₂

Because p does not say "how much", the **Vargha–Delaney A₁₂** (2000) is given too:

A₁₂ = P(a random run of ACO is better than a random run of GA) + ½ · P(tie) = U / 900.

- 0.5: no difference; 1.0: ACO is better in every pair; 0.0: GA is better in every pair.
- Words used by Vargha and Delaney for |A₁₂ − 0.5|: < 0.06 negligible, < 0.14 small,
  < 0.21 medium, otherwise large.

It answers the question of the task directly and is the measure recommended for randomized
algorithms (Arcuri, Briand 2011).

## 5. Several tests: the Holm correction

At α = 0.05 one test in twenty says "significant" by pure chance. The main conclusion uses
**two tests** (one per instance), so their p-values are corrected with the **Holm method**:
sort the p-values, multiply the smallest by 2 and the next by 1, keep them non-decreasing.
A difference is called significant if the corrected p < 0.05. Holm controls the chance of
even one false "significant" in the family and is never worse than Bonferroni.

In the **tuning** series there are many more comparisons (each setting vs the base of its
series, 10 runs). There the tests are only a **hint** and no correction is made: the
parameters are chosen by the mean gap and the convergence plots, and the final claim is
made only by the corrected test above.

## 6. How the result is read

| Corrected p | A₁₂ | Conclusion |
|---|---|---|
| < 0.05 | far from 0.5 | one method is better, and by how much A₁₂ says |
| < 0.05 | close to 0.5 | the difference is real but too small to matter |
| ≥ 0.05 | any | the difference cannot be told from the randomness of the runs; it is **not** proof that the methods are equal |

## References

- H. B. Mann, D. R. Whitney (1947). On a test of whether one of two random variables is
  stochastically larger than the other. *Annals of Mathematical Statistics* 18(1).
- A. Vargha, H. D. Delaney (2000). A critique and improvement of the CL common language
  effect size statistics of McGraw and Wong. *Journal of Educational and Behavioral
  Statistics* 25(2).
- S. Holm (1979). A simple sequentially rejective multiple test procedure. *Scandinavian
  Journal of Statistics* 6(2).
- A. Arcuri, L. Briand (2011). A practical guide for using statistical tests to assess
  randomized algorithms in software engineering. *ICSE 2011*.
