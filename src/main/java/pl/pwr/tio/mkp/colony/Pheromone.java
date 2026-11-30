package pl.pwr.tio.mkp.colony;

import java.util.Arrays;

// Pheromone (feromon) tau_j of every part: the memory of the colony, how often the part
// was in good solutions. MAX-MIN Ant System (Stützle, Hoos 2000):
// - every level stays between tau_min and tau_max, so no part is forgotten for good
//   and no part takes over;
// - all levels start at tau_max, so the first iterations explore.
// A part reinforced in every iteration settles where evaporation = deposit:
// tau * rho = DELTA, so tau_max = DELTA / rho.
public final class Pheromone {

    // amount left by one ant with share 1
    private static final double DELTA = 1;

    private final double[] levels;

    // rho, evaporation rate (współczynnik parowania): share of tau lost per iteration
    private final double evaporation;

    private final double max;

    private final double min;

    // floor = tau_min / tau_max
    public Pheromone(final int components, final double evaporation, final double floor) {
        if (evaporation <= 0 || evaporation > 1) {
            throw new IllegalArgumentException("Evaporation must be in (0, 1]: " + evaporation);
        }
        if (floor < 0 || floor > 1) {
            throw new IllegalArgumentException("Floor must be in [0, 1]: " + floor);
        }
        this.evaporation = evaporation;
        this.max = Pheromone.DELTA / evaporation;
        this.min = this.max * floor;
        this.levels = new double[components];
        Arrays.fill(this.levels, this.max);
    }

    public double level(final int part) {
        return this.levels[part];
    }

    // "grass grows back": every level loses the share rho
    public void evaporate() {
        for (int part = 0; part < this.levels.length; ++part) {
            this.levels[part] = this.bounded((1 - this.evaporation) * this.levels[part]);
        }
    }

    // "ants walked here again": every part of the solution gets share * DELTA
    public void deposit(final Solution solution, final double share) {
        for (final int part : solution.parts()) {
            this.levels[part] = this.bounded(this.levels[part] + share * Pheromone.DELTA);
        }
    }

    private double bounded(final double level) {
        return Math.max(this.min, Math.min(this.max, level));
    }
}
