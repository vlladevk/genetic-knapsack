package pl.pwr.tio.mkp;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import pl.pwr.tio.mkp.engine.EvolutionResult;
import pl.pwr.tio.mkp.experiment.ExperimentPlan;
import pl.pwr.tio.mkp.experiment.ExperimentRunner;
import pl.pwr.tio.mkp.experiment.PenaltyType;
import pl.pwr.tio.mkp.experiment.Plots;
import pl.pwr.tio.mkp.experiment.RunConfig;
import pl.pwr.tio.mkp.experiment.RunOutcome;
import pl.pwr.tio.mkp.experiment.SummaryTable;
import pl.pwr.tio.mkp.experiment.TaskThreePlan;
import pl.pwr.tio.mkp.experiment.TaskThreeRunner;
import pl.pwr.tio.mkp.experiment.TaskTwoPlan;
import pl.pwr.tio.mkp.genetic.Individual;
import pl.pwr.tio.mkp.knapsack.CsvInstanceReader;
import pl.pwr.tio.mkp.knapsack.KnapsackCodec;
import pl.pwr.tio.mkp.knapsack.KnapsackInstance;

// Runs the toy example and the experiments of task 3 (results/zadanie-3).
// Args: --zadanie-1 / --zadanie-2 run the experiments of task 1 (results/) or task 2
// (results/zadanie-2) instead; --no-plots skips Python; -Dpython=python3 changes the
// Python command.
public final class Main {

    private static final Path DATA = Path.of("data");

    private static final Path RESULTS = Path.of("results");

    private static final Path RESULTS_TWO = Main.RESULTS.resolve("zadanie-2");

    private static final Path RESULTS_THREE = Main.RESULTS.resolve("zadanie-3");

    private static final Path SCRIPTS = Path.of("scripts");

    // GA is random, one run proves nothing: every configuration runs 10 times,
    // seeds 1..10, and the summary shows mean, std, min, max
    private static final int RUNS = 10;

    // the final comparison of task 3: 30 runs, so that a small difference can be detected
    private static final int FINAL_RUNS = 30;

    // Optima: 110100 = tent + food + torch for the toy; the other two come from
    // OR-Library. All three are proven by an exact solver: scripts/exact.py
    private static final double TOY_OPTIMUM = 23;

    private static final double MKNAP1_6_OPTIMUM = 16537;

    private static final double MKNAPCB1_0_OPTIMUM = 24381;

    private static final int TOY_POPULATION = 30;

    private static final int TOY_GENERATIONS = 50;

    private static final double TOY_CROSSOVER = 0.9;

    private static final String NO_PLOTS = "--no-plots";

    private static final String TASK_ONE = "--zadanie-1";

    private static final String TASK_TWO = "--zadanie-2";

    private Main() {
    }

    public static void main(final String[] args) throws IOException {
        final CsvInstanceReader reader = new CsvInstanceReader();
        final KnapsackInstance toy = reader.read(Main.DATA.resolve("toy.csv"), Main.TOY_OPTIMUM);
        Main.toy(toy);
        final List<KnapsackInstance> instances = List.of(
            reader.read(Main.DATA.resolve("mknap1-6.csv"), Main.MKNAP1_6_OPTIMUM),
            reader.read(Main.DATA.resolve("mknapcb1-0.csv"), Main.MKNAPCB1_0_OPTIMUM)
        );
        final List<String> options = List.of(args);
        final Path results;
        if (options.contains(Main.TASK_ONE) || options.contains(Main.TASK_TWO)) {
            results = Main.genetic(instances, options.contains(Main.TASK_ONE));
        } else {
            results = Main.colony(instances);
        }
        if (!options.contains(Main.NO_PLOTS)) {
            final String script;
            if (options.contains(Main.TASK_ONE)) {
                script = "plots.py";
            } else if (options.contains(Main.TASK_TWO)) {
                script = "plots2.py";
            } else {
                script = "plots3.py";
            }
            new Plots(System.getProperty("python", "python"), Main.SCRIPTS.resolve(script))
                .draw(results);
        }
    }

    // experiments of task 1 or 2 (genetic algorithm)
    private static Path genetic(final List<KnapsackInstance> instances, final boolean taskOne)
        throws IOException {
        final Path results;
        if (taskOne) {
            results = Main.RESULTS;
        } else {
            results = Main.RESULTS_TWO;
        }
        final ExperimentRunner runner = new ExperimentRunner(results, Main.RUNS);
        for (final KnapsackInstance instance : instances) {
            final long start = System.nanoTime();
            final List<RunConfig> configs;
            if (taskOne) {
                configs = new ExperimentPlan().configs(instance);
            } else {
                configs = new TaskTwoPlan().configs(instance);
            }
            final List<RunOutcome> outcomes = runner.run(instance, configs);
            new SummaryTable().print(instance, outcomes, System.out);
            System.out.printf("(%d runs in %.1f s)%n", outcomes.size(),
                (System.nanoTime() - start) / 1e9);
        }
        return results;
    }

    // experiments of task 3: tuning of the ant colony (10 runs per configuration), then
    // the final comparison with the GA of task 2 (30 runs each)
    private static Path colony(final List<KnapsackInstance> instances) throws IOException {
        final TaskThreePlan plan = new TaskThreePlan();
        final TaskThreeRunner tuning = new TaskThreeRunner(Main.RESULTS_THREE.resolve("tuning"),
            Main.RUNS);
        final TaskThreeRunner last = new TaskThreeRunner(Main.RESULTS_THREE.resolve("final"),
            Main.FINAL_RUNS);
        for (final KnapsackInstance instance : instances) {
            final long start = System.nanoTime();
            final int count = tuning.run(instance, plan.tuning(), List.of()).size()
                + last.run(instance, plan.finalColony(), plan.finalGenetic(instance)).size();
            System.out.printf("%s: %d runs in %.1f s%n", instance, count,
                (System.nanoTime() - start) / 1e9);
        }
        return Main.RESULTS_THREE;
    }

    // solves the toy example and prints the best feasible chromosome and its items
    private static void toy(final KnapsackInstance toy) {
        // base configuration of ExperimentPlan, only fewer generations
        final RunConfig config = RunConfig.taskOne("toy", "base", Main.TOY_POPULATION,
            Main.TOY_GENERATIONS, Main.TOY_CROSSOVER, 1.0 / toy.size(), PenaltyType.LINEAR);
        final Optional<Individual> best = config.engine(toy, 1).stream()
            .limit(Main.TOY_GENERATIONS + 1L)
            .map(EvolutionResult::bestFeasible)
            .flatMap(Optional::stream)
            .max(Comparator.comparingDouble(Individual::fitness));
        System.out.println("Toy example " + toy + ", optimum " + toy.optimum());
        best.ifPresent(ind -> System.out.println("  best " + ind.chromosome() + " value "
            + ind.fitness() + " items " + new KnapsackCodec(toy).decode(ind.chromosome())
            .stream().map(item -> "#" + item.index()).toList()));
    }
}
