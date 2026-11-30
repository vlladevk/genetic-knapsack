package pl.pwr.tio.mkp.colony;

// Parameters of the ant colony.
// ants: k, ants per iteration; alpha: weight of pheromone tau; beta: weight of eta;
// evaporation: rho; floor: tau_min / tau_max; reinforcement: who leaves pheromone.
public record ColonySettings(
    int ants,
    double alpha,
    double beta,
    double evaporation,
    double floor,
    Reinforcement reinforcement
) {

    public ColonySettings {
        if (ants < 1) {
            throw new IllegalArgumentException("Colony needs at least one ant: " + ants);
        }
        if (alpha < 0 || beta < 0) {
            throw new IllegalArgumentException("Alpha and beta must not be negative: "
                + alpha + ", " + beta);
        }
    }
}
