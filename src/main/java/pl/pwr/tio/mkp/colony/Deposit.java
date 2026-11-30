package pl.pwr.tio.mkp.colony;

// One solution that leaves pheromone after an iteration, and its share of DELTA.
public record Deposit(Solution solution, double share) {
}
