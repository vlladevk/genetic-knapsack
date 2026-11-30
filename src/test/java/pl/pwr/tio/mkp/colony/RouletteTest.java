package pl.pwr.tio.mkp.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class RouletteTest {

    private static final int SPINS = 100_000;

    @Test
    void chanceIsProportionalToTheWeight() {
        final Roulette roulette = new Roulette(new double[] {1, 0, 3});
        final Random random = new Random(1);
        final int[] hits = new int[3];
        for (int spin = 0; spin < RouletteTest.SPINS; ++spin) {
            ++hits[roulette.spin(random)];
        }
        assertEquals(0, hits[1]);
        assertEquals(0.25, (double) hits[0] / RouletteTest.SPINS, 0.01);
        assertEquals(0.75, (double) hits[2] / RouletteTest.SPINS, 0.01);
    }

    @Test
    void allZeroWeightsGiveEveryIndexAChance() {
        final Roulette roulette = new Roulette(new double[] {0, 0});
        final Random random = new Random(1);
        final int[] hits = new int[2];
        for (int spin = 0; spin < 1000; ++spin) {
            ++hits[roulette.spin(random)];
        }
        assertTrue(hits[0] > 0 && hits[1] > 0);
    }
}
