package pl.pwr.tio.mkp.colony;

import java.util.Comparator;
import java.util.List;

// One iteration (iteracja): the solutions of all ants and the best one found so far
// (record). Iteration 0 is built with the initial pheromone.
public record Iteration(int number, List<Solution> built, Solution record) {

    private static final Comparator<Solution> BY_VALUE =
        Comparator.comparingDouble(Solution::value);

    public Iteration {
        if (built.isEmpty()) {
            throw new IllegalArgumentException("Iteration must have at least one ant");
        }
        built = List.copyOf(built);
    }

    // the best ant of this iteration
    public Solution best() {
        return this.built.stream().max(Iteration.BY_VALUE).orElseThrow();
    }

    public double average() {
        return this.built.stream().mapToDouble(Solution::value).average().orElseThrow();
    }

    // Diversity (różnorodność), as in the GA: mean Hamming distance between the
    // solutions of two ants, as a share of all parts, 0..1. 0 = all ants built the same.
    // If k of A ants took part j, then k * (A - k) of the A * (A - 1) / 2 pairs differ there.
    public double diversity(final int components) {
        final int[] taken = new int[components];
        for (final Solution solution : this.built) {
            for (final int part : solution.parts()) {
                ++taken[part];
            }
        }
        final int ants = this.built.size();
        double differing = 0;
        for (final int count : taken) {
            differing += (double) count * (ants - count);
        }
        final double pairs = ants * (ants - 1) / 2.0;
        final double result;
        if (pairs == 0) {
            result = 0;
        } else {
            result = differing / pairs / components;
        }
        return result;
    }
}
