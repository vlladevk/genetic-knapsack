package pl.pwr.tio.mkp.knapsack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.pwr.tio.mkp.colony.AntColony;
import pl.pwr.tio.mkp.colony.ColonySettings;
import pl.pwr.tio.mkp.colony.Iteration;
import pl.pwr.tio.mkp.colony.Partial;
import pl.pwr.tio.mkp.colony.Reinforcement;
import pl.pwr.tio.mkp.colony.Solution;

// Toy example: tent, food, pot, torch, book, guitar; capacity 10 kg and 10 l;
// optimum 23 = tent + food + torch.
final class KnapsackTaskTest {

    private static final double DELTA = 1e-9;

    private static final ColonySettings SETTINGS =
        new ColonySettings(10, 1, 2, 0.1, 0.01, Reinforcement.ITERATION_BEST);

    private static KnapsackTask task;

    @BeforeAll
    static void readToy() throws IOException {
        task = new KnapsackTask(new CsvInstanceReader().read(Path.of("data", "toy.csv"), 23));
    }

    @Test
    void desirabilityIsValuePerShareOfTheKnapsack() {
        // tent: value 10, takes 5/10 of the weight and 6/10 of the volume
        assertEquals(10 / 1.1, task.desirability(0), KnapsackTaskTest.DELTA);
    }

    @Test
    void itemThatDoesNotFitIsNotAccepted() {
        final Partial partial = task.start();
        partial.add(0);
        partial.add(1);
        // pot: 3 more litres, 11 > 10
        assertFalse(partial.accepts(2));
        assertTrue(partial.accepts(3));
        assertFalse(partial.accepts(0));
        assertEquals(18, partial.value(), KnapsackTaskTest.DELTA);
    }

    @Test
    void everyAntBuildsAFeasibleAndFullKnapsack() {
        new AntColony(task, KnapsackTaskTest.SETTINGS, 1).stream().limit(20)
            .flatMap(iteration -> iteration.built().stream())
            .forEach(solution -> {
                final Partial partial = task.start();
                solution.parts().forEach(partial::add);
                for (int item = 0; item < task.components(); ++item) {
                    assertFalse(partial.accepts(item), "something still fits: " + item);
                }
            });
    }

    @Test
    void colonyFindsTheOptimum() {
        final Solution record = new AntColony(task, KnapsackTaskTest.SETTINGS, 1).stream()
            .limit(30)
            .reduce((first, second) -> second)
            .map(Iteration::record)
            .orElseThrow();
        assertEquals(23, record.value(), KnapsackTaskTest.DELTA);
        assertEquals(List.of(0, 1, 3), record.parts().stream().sorted().toList());
    }

    @Test
    void sameSeedGivesTheSameRun() {
        final Map<Integer, Double> first = this.averages(7);
        assertEquals(first, this.averages(7));
    }

    private Map<Integer, Double> averages(final long seed) {
        return new AntColony(task, KnapsackTaskTest.SETTINGS, seed).stream().limit(10)
            .collect(Collectors.toMap(Iteration::number, Iteration::average));
    }
}
