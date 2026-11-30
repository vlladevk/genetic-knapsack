package pl.pwr.tio.mkp.experiment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import pl.pwr.tio.mkp.colony.ColonySettings;
import pl.pwr.tio.mkp.colony.Reinforcement;
import pl.pwr.tio.mkp.knapsack.KnapsackInstance;

// Experiments of task 3: the same knapsack solved by the ant colony (MAX-MIN Ant System).
// Every configuration gets the budget of the final series of task 2: 50 040 solutions
// (fitness evaluations), so iterations = BUDGET / ants.
// Base: k = 20 ants, alpha = 1, beta = 2, rho = 0.1, tau_min = tau_max / 100,
// the best ant of the iteration reinforces. Tuning, one parameter at a time:
//   K  number of ants      A  alpha (weight of pheromone)    B  beta (weight of eta)
//   R  evaporation rho     M  tau_min / tau_max              D  who reinforces
//   G  the two instances liked different values in K, A, B and D, so these four are
//      also tried in every combination (2 x 2 x 2 x 2): one parameter at a time does not
//      see how they interact (the lesson of series H in task 2)
// Final: the best combination of G vs the best GA of task 2, the same budget, 30 runs.
public final class TaskThreePlan {

    public static final int BUDGET = 50_040;

    private static final ColonySettings BASE =
        new ColonySettings(20, 1, 2, 0.1, 0.01, Reinforcement.ITERATION_BEST);

    // the best combination of series G: the lowest mean gap of the two instances
    // (0.096 % and 0.228 %)
    private static final ColonySettings TUNED =
        new ColonySettings(30, 1, 1, 0.1, 0.01, Reinforcement.ITERATION_BEST);

    // the winner of task 2: tournament + 1 elite, two-point pc = 0.9, bit-flip 1/n, P = 30;
    // G = 1667 gives 30 * 1668 = 50 040 evaluations
    private static final int GA_POPULATION = 30;

    private static final int GA_GENERATIONS = 1667;

    public List<ColonyConfig> tuning() {
        final ColonySettings base = TaskThreePlan.BASE;
        final List<ColonyConfig> configs = new ArrayList<>();
        for (final int ants : new int[] {10, 20, 30, 60}) {
            configs.add(TaskThreePlan.config("K-ants", "k=" + ants, base.withAnts(ants)));
        }
        for (final double alpha : new double[] {0, 0.5, 1, 2}) {
            configs.add(TaskThreePlan.config("A-alpha", "alpha=" + alpha,
                base.withAlpha(alpha)));
        }
        for (final double beta : new double[] {0, 1, 2, 5}) {
            configs.add(TaskThreePlan.config("B-beta", "beta=" + beta, base.withBeta(beta)));
        }
        for (final double rho : new double[] {0.02, 0.05, 0.1, 0.2}) {
            configs.add(TaskThreePlan.config("R-evaporation", "rho=" + rho,
                base.withEvaporation(rho)));
        }
        for (final double floor : new double[] {0, 0.001, 0.01, 0.1}) {
            configs.add(TaskThreePlan.config("M-floor", "tau_min=tau_max*" + floor,
                base.withFloor(floor)));
        }
        for (final Reinforcement who : Reinforcement.values()) {
            configs.add(TaskThreePlan.config("D-reinforcement",
                who.name().toLowerCase(Locale.ROOT).replace('_', ' '),
                base.withReinforcement(who)));
        }
        configs.addAll(this.grid());
        return configs;
    }

    public List<ColonyConfig> grid() {
        final List<ColonyConfig> configs = new ArrayList<>();
        for (final double alpha : new double[] {0.5, 1}) {
            for (final double beta : new double[] {1, 2}) {
                for (final int ants : new int[] {20, 30}) {
                    for (final Reinforcement who : new Reinforcement[] {
                        Reinforcement.ITERATION_BEST, Reinforcement.BEST_SO_FAR,
                    }) {
                        final ColonySettings settings = TaskThreePlan.BASE.withAlpha(alpha)
                            .withBeta(beta).withAnts(ants).withReinforcement(who);
                        configs.add(TaskThreePlan.config("G-grid",
                            TaskThreePlan.name(settings), settings));
                    }
                }
            }
        }
        return configs;
    }

    public List<ColonyConfig> finalColony() {
        return List.of(TaskThreePlan.config("Z-final", "ACO", TaskThreePlan.TUNED));
    }

    public List<RunConfig> finalGenetic(final KnapsackInstance instance) {
        return List.of(new RunConfig("Z-final", "GA", TaskThreePlan.GA_POPULATION,
            TaskThreePlan.GA_GENERATIONS, SelectionType.TOURNAMENT, 1, CrossoverType.TWO_POINT,
            0.9, MutationType.BIT_FLIP, 1.0 / instance.size(), 0, PenaltyType.LINEAR));
    }

    // e.g. "a=1.0 b=2.0 k=20 iteration best"
    private static String name(final ColonySettings settings) {
        return "a=" + settings.alpha() + " b=" + settings.beta() + " k=" + settings.ants()
            + " " + settings.reinforcement().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static ColonyConfig config(final String series, final String label,
        final ColonySettings settings) {
        return new ColonyConfig(series, label, settings, TaskThreePlan.BUDGET / settings.ants());
    }
}
