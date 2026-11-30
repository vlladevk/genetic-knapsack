package pl.pwr.tio.mkp.colony;

// What the ants know about the problem, and nothing more. A solution is built from
// parts 0..components-1 added one by one (for the knapsack: part = item).
// Nothing in this package is specific to the knapsack.
public interface Task {

    int components();

    // eta (heurystyka): how good the part is on its own, before any pheromone; > 0
    double desirability(int part);

    // a new, empty solution
    Partial start();
}
