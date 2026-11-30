package pl.pwr.tio.mkp.colony;

import java.util.Random;

// Roulette wheel (koło ruletki): position i gets a sector of size weights[i], so it is
// picked with probability weights[i] / sum. A random point in [0, sum) falls into
// exactly one sector.
final class Roulette {

    // cumulative[i] = weights[0] + ... + weights[i]
    private final double[] cumulative;

    Roulette(final double[] weights) {
        if (weights.length == 0) {
            throw new IllegalArgumentException("Roulette needs at least one sector");
        }
        this.cumulative = new double[weights.length];
        double sum = 0;
        for (int idx = 0; idx < weights.length; ++idx) {
            if (weights[idx] < 0) {
                throw new IllegalArgumentException("Weight must not be negative: " + weights[idx]);
            }
            sum += weights[idx];
            this.cumulative[idx] = sum;
        }
    }

    // index of the picked sector; all weights 0 = every index has the same chance
    int spin(final Random random) {
        final double total = this.cumulative[this.cumulative.length - 1];
        int picked = this.cumulative.length - 1;
        if (total == 0) {
            picked = random.nextInt(this.cumulative.length);
        } else {
            final double point = random.nextDouble() * total;
            for (int idx = 0; idx < this.cumulative.length; ++idx) {
                if (point < this.cumulative[idx]) {
                    picked = idx;
                    break;
                }
            }
        }
        return picked;
    }
}
