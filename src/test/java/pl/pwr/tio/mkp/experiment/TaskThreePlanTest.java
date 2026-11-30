package pl.pwr.tio.mkp.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.pwr.tio.mkp.knapsack.CsvInstanceReader;
import pl.pwr.tio.mkp.knapsack.KnapsackInstance;

final class TaskThreePlanTest {

    private final TaskThreePlan plan = new TaskThreePlan();

    @Test
    void everyColonyGetsTheBudgetOfTaskTwo() {
        for (final ColonyConfig config : this.plan.tuning()) {
            assertEquals(TaskThreePlan.BUDGET, config.evaluations(config.iterations() - 1),
                config.label());
        }
        final ColonyConfig last = this.plan.finalColony().get(0);
        assertEquals(TaskThreePlan.BUDGET, last.evaluations(last.iterations() - 1));
    }

    @Test
    void geneticAlgorithmGetsTheSameBudget() throws IOException {
        final KnapsackInstance toy = new CsvInstanceReader().read(Path.of("data", "toy.csv"), 23);
        final RunConfig genetic = this.plan.finalGenetic(toy).get(0);
        assertEquals(TaskThreePlan.BUDGET, genetic.evaluations(genetic.generations()));
    }

    @Test
    void gridHasEveryCombination() {
        final List<ColonyConfig> grid = this.plan.grid();
        assertEquals(16, grid.size());
        assertEquals(16, grid.stream().map(ColonyConfig::label).distinct().count());
    }
}
