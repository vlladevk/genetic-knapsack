package pl.pwr.tio.mkp.experiment;

import pl.pwr.tio.mkp.colony.AntColony;
import pl.pwr.tio.mkp.colony.ColonySettings;
import pl.pwr.tio.mkp.knapsack.KnapsackInstance;
import pl.pwr.tio.mkp.knapsack.KnapsackTask;

// One configuration of the ant colony; iterations = stop condition (warunek stopu).
public record ColonyConfig(String series, String label, ColonySettings settings,
    int iterations) {

    // solutions built (= fitness evaluations) up to the given iteration, 0-based
    public long evaluations(final int iteration) {
        return (long) this.settings.ants() * (iteration + 1);
    }

    public AntColony colony(final KnapsackInstance instance, final long seed) {
        return new AntColony(new KnapsackTask(instance), this.settings, seed);
    }
}
