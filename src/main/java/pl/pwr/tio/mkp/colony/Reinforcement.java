package pl.pwr.tio.mkp.colony;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Who leaves pheromone after an iteration (wzmacnianie śladu).
public enum Reinforcement {

    // the best ant of this iteration (MAX-MIN Ant System)
    ITERATION_BEST,

    // the best solution found so far, maybe in an earlier iteration: faster, greedier
    BEST_SO_FAR,

    // the 3 best ants of this iteration, the better the more: 3/6, 2/6, 1/6
    // (rank-based Ant System, Bullnheimer, Hartl, Strauss 1999); together 1, as the others
    RANKED;

    private static final int RANKS = 3;

    public List<Deposit> deposits(final Iteration iteration) {
        final List<Deposit> result;
        switch (this) {
            case ITERATION_BEST -> result = List.of(new Deposit(iteration.best(), 1));
            case BEST_SO_FAR -> result = List.of(new Deposit(iteration.record(), 1));
            default -> result = Reinforcement.ranked(iteration);
        }
        return result;
    }

    private static List<Deposit> ranked(final Iteration iteration) {
        final List<Solution> sorted = iteration.built().stream()
            .sorted(Comparator.comparingDouble(Solution::value).reversed())
            .limit(Reinforcement.RANKS)
            .toList();
        final int total = Reinforcement.RANKS * (Reinforcement.RANKS + 1) / 2;
        final List<Deposit> result = new ArrayList<>(sorted.size());
        for (int rank = 0; rank < sorted.size(); ++rank) {
            result.add(new Deposit(sorted.get(rank),
                (double) (Reinforcement.RANKS - rank) / total));
        }
        return result;
    }
}
