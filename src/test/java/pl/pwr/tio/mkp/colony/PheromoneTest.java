package pl.pwr.tio.mkp.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PheromoneTest {

    private static final double DELTA = 1e-9;

    @Test
    void startsAtTheCeilingDeltaOverRho() {
        assertEquals(10, new Pheromone(3, 0.1, 0.01).level(2), PheromoneTest.DELTA);
    }

    @Test
    void evaporationTakesTheShareRho() {
        final Pheromone pheromone = new Pheromone(3, 0.1, 0.01);
        pheromone.evaporate();
        assertEquals(9, pheromone.level(0), PheromoneTest.DELTA);
    }

    @Test
    void depositAddsOnlyToTheChosenParts() {
        final Pheromone pheromone = new Pheromone(3, 0.1, 0.01);
        pheromone.evaporate();
        pheromone.deposit(new Solution(List.of(1), 5), 0.5);
        assertEquals(9, pheromone.level(0), PheromoneTest.DELTA);
        assertEquals(9.5, pheromone.level(1), PheromoneTest.DELTA);
    }

    @Test
    void levelNeverGoesAboveTheCeiling() {
        final Pheromone pheromone = new Pheromone(1, 0.1, 0.01);
        pheromone.deposit(new Solution(List.of(0), 5), 1);
        assertEquals(10, pheromone.level(0), PheromoneTest.DELTA);
    }

    @Test
    void forgottenPartStopsAtTheFloor() {
        final Pheromone pheromone = new Pheromone(1, 0.1, 0.01);
        for (int iteration = 0; iteration < 1000; ++iteration) {
            pheromone.evaporate();
        }
        assertEquals(0.1, pheromone.level(0), PheromoneTest.DELTA);
    }
}
