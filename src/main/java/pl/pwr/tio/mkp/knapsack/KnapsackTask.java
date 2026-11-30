package pl.pwr.tio.mkp.knapsack;

import java.util.ArrayList;
import java.util.List;
import pl.pwr.tio.mkp.colony.Partial;
import pl.pwr.tio.mkp.colony.Task;

// The knapsack as seen by the ants (the GA sees it through KnapsackProblem).
// Part j = item j. An item is accepted only if it fits into the remaining capacity
// of every constraint, so every knapsack is feasible and no penalty is needed.
public final class KnapsackTask implements Task {

    // rounding error of decimal weights, as in KnapsackProblem
    private static final double TOLERANCE = 1e-9;

    private final KnapsackInstance instance;

    public KnapsackTask(final KnapsackInstance instance) {
        this.instance = instance;
    }

    @Override
    public int components() {
        return this.instance.size();
    }

    // eta_j = value / relative weight, relative weight = sum over constraints of
    // weight / capacity: the share of the knapsack the item takes. Constraints have
    // different scales, so the weights are not added directly.
    @Override
    public double desirability(final int part) {
        final Item item = this.instance.item(part);
        double relative = 0;
        for (int constraint = 0; constraint < this.instance.dimensions(); ++constraint) {
            relative += item.weight(constraint) / this.instance.capacity(constraint);
        }
        return item.value() / Math.max(relative, KnapsackTask.TOLERANCE);
    }

    @Override
    public Partial start() {
        return new Filling();
    }

    // knapsack being filled by one ant
    private final class Filling implements Partial {

        private final boolean[] taken = new boolean[KnapsackTask.this.instance.size()];

        // load[i] = total weight in constraint i
        private final double[] load = new double[KnapsackTask.this.instance.dimensions()];

        private final List<Integer> parts = new ArrayList<>();

        private double total;

        @Override
        public boolean accepts(final int part) {
            final Item item = KnapsackTask.this.instance.item(part);
            boolean fits = !this.taken[part];
            for (int constraint = 0; fits && constraint < this.load.length; ++constraint) {
                fits = this.load[constraint] + item.weight(constraint)
                    <= KnapsackTask.this.instance.capacity(constraint) + KnapsackTask.TOLERANCE;
            }
            return fits;
        }

        @Override
        public void add(final int part) {
            if (!this.accepts(part)) {
                throw new IllegalArgumentException("Item " + part + " does not fit");
            }
            final Item item = KnapsackTask.this.instance.item(part);
            this.taken[part] = true;
            for (int constraint = 0; constraint < this.load.length; ++constraint) {
                this.load[constraint] += item.weight(constraint);
            }
            this.parts.add(part);
            this.total += item.value();
        }

        @Override
        public List<Integer> parts() {
            return List.copyOf(this.parts);
        }

        @Override
        public double value() {
            return this.total;
        }
    }
}
