package pl.pwr.tio.mkp.colony;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

// Ant colony optimization (algorytm mrówkowy), MAX-MIN Ant System.
// One iteration: every ant builds a solution with the current pheromone.
// Between iterations: pheromone evaporates, then the chosen ants reinforce their parts.
// The answer is the best solution of all iterations (record).
public final class AntColony {

    private final Task task;

    private final ColonySettings settings;

    private final long seed;

    // eta_j^beta; does not change during a run
    private final double[] desirability;

    public AntColony(final Task task, final ColonySettings settings, final long seed) {
        this.task = task;
        this.settings = settings;
        this.seed = seed;
        this.desirability = new double[task.components()];
        for (int part = 0; part < this.desirability.length; ++part) {
            this.desirability[part] = Math.pow(task.desirability(part), settings.beta());
        }
    }

    // Infinite stream of iterations 0, 1, 2, ...; the stop condition (warunek stopu) is
    // set by the caller with limit(). One Random per run: the same seed, the same run.
    public Stream<Iteration> stream() {
        final Random random = new Random(this.seed);
        final Pheromone pheromone = new Pheromone(this.task.components(),
            this.settings.evaporation(), this.settings.floor());
        final Solution nothing = new Solution(List.of(), 0);
        return Stream.iterate(this.iteration(0, pheromone, random, nothing),
            previous -> {
                this.reinforce(pheromone, previous);
                return this.iteration(previous.number() + 1, pheromone, random,
                    previous.record());
            });
    }

    private Iteration iteration(final int number, final Pheromone pheromone,
        final Random random, final Solution record) {
        final double[] attractiveness = this.attractiveness(pheromone);
        final List<Solution> built = new ArrayList<>(this.settings.ants());
        for (int ant = 0; ant < this.settings.ants(); ++ant) {
            built.add(new Ant(this.task).build(attractiveness, random));
        }
        Solution best = record;
        for (final Solution solution : built) {
            best = best.better(solution);
        }
        return new Iteration(number, built, best);
    }

    private void reinforce(final Pheromone pheromone, final Iteration done) {
        pheromone.evaporate();
        for (final Deposit deposit : this.settings.reinforcement().deposits(done)) {
            pheromone.deposit(deposit.solution(), deposit.share());
        }
    }

    // tau_j^alpha * eta_j^beta for every part; computed once per iteration, because the
    // pheromone changes only between iterations
    private double[] attractiveness(final Pheromone pheromone) {
        final double[] result = new double[this.desirability.length];
        for (int part = 0; part < result.length; ++part) {
            result[part] = Math.pow(pheromone.level(part), this.settings.alpha())
                * this.desirability[part];
        }
        return result;
    }
}
