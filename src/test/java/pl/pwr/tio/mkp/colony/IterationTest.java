package pl.pwr.tio.mkp.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class IterationTest {

    private static final double DELTA = 1e-9;

    private final Iteration iteration = new Iteration(0, List.of(
        new Solution(List.of(0, 1), 5),
        new Solution(List.of(0, 2), 7),
        new Solution(List.of(0, 2), 6)
    ), new Solution(List.of(1), 9));

    @Test
    void bestIsTheBestAntOfThisIteration() {
        assertEquals(7, this.iteration.best().value(), IterationTest.DELTA);
    }

    @Test
    void diversityIsTheMeanHammingDistance() {
        // pairs differ in 2, 2, 0 of 3 parts
        assertEquals(4.0 / 3 / 3, this.iteration.diversity(3), IterationTest.DELTA);
    }

    @Test
    void rankedReinforcementGivesTheBetterAntsMore() {
        final List<Deposit> deposits = Reinforcement.RANKED.deposits(this.iteration);
        assertEquals(7, deposits.get(0).solution().value(), IterationTest.DELTA);
        assertEquals(3.0 / 6, deposits.get(0).share(), IterationTest.DELTA);
        assertEquals(2.0 / 6, deposits.get(1).share(), IterationTest.DELTA);
        assertEquals(1.0 / 6, deposits.get(2).share(), IterationTest.DELTA);
    }

    @Test
    void bestSoFarReinforcementUsesTheRecord() {
        assertEquals(9, Reinforcement.BEST_SO_FAR.deposits(this.iteration).get(0)
            .solution().value(), IterationTest.DELTA);
    }
}
