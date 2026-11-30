package pl.pwr.tio.mkp.experiment;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import pl.pwr.tio.mkp.colony.ColonySettings;
import pl.pwr.tio.mkp.colony.Iteration;
import pl.pwr.tio.mkp.engine.EvolutionResult;
import pl.pwr.tio.mkp.genetic.Individual;
import pl.pwr.tio.mkp.knapsack.KnapsackInstance;

// Runs the ant colony and the GA with seeds 1..runs and writes the same columns for both
// into <output>/<instance>/history.csv (every iteration / generation) and runs.csv
// (one row per run), so both can be drawn on one plot. Seeds of one configuration run
// in parallel; every run has its own Random, so the result does not depend on the order.
public final class TaskThreeRunner {

    private static final String[] HISTORY = {
        "algorithm", "series", "label", "seed", "iteration", "evaluations", "best", "average",
        "best_ever", "diversity",
    };

    private static final String[] RUNS = {
        "instance", "algorithm", "series", "label", "ants", "alpha", "beta", "rho", "floor",
        "reinforcement", "seed", "best", "found_at", "optimum",
    };

    private static final String ACO = "ACO";

    private static final String GA = "GA";

    private final Path output;

    private final int runs;

    public TaskThreeRunner(final Path output, final int runs) {
        if (runs < 1) {
            throw new IllegalArgumentException("Number of runs must be at least 1: " + runs);
        }
        this.output = output;
        this.runs = runs;
    }

    // best value of every run, in the order of the configurations
    public List<Double> run(final KnapsackInstance instance, final List<ColonyConfig> colonies,
        final List<RunConfig> genetic) throws IOException {
        final Path dir = this.output.resolve(instance.name());
        Files.createDirectories(dir);
        final List<Double> best = new ArrayList<>();
        try (PrintWriter history = TaskThreeRunner.open(dir.resolve("history.csv"));
            PrintWriter summary = TaskThreeRunner.open(dir.resolve("runs.csv"))) {
            history.println(String.join(",", TaskThreeRunner.HISTORY));
            summary.println(String.join(",", TaskThreeRunner.RUNS));
            for (final ColonyConfig config : colonies) {
                for (final Run run : this.seeds().mapToObj(seed -> this.colony(instance, config,
                    seed)).toList()) {
                    run.write(history, summary);
                    best.add(run.best());
                }
            }
            for (final RunConfig config : genetic) {
                for (final Run run : this.seeds().mapToObj(seed -> this.genetic(instance, config,
                    seed)).toList()) {
                    run.write(history, summary);
                    best.add(run.best());
                }
            }
        }
        return best;
    }

    private LongStream seeds() {
        return LongStream.rangeClosed(1, this.runs).parallel();
    }

    private Run colony(final KnapsackInstance instance, final ColonyConfig config,
        final long seed) {
        final Iterator<Iteration> iterations = config.colony(instance, seed).stream()
            .limit(config.iterations())
            .iterator();
        final List<String> lines = new ArrayList<>(config.iterations());
        double best = 0;
        long found = 0;
        while (iterations.hasNext()) {
            final Iteration iteration = iterations.next();
            final long evaluations = config.evaluations(iteration.number());
            if (iteration.record().value() > best) {
                best = iteration.record().value();
                found = evaluations;
            }
            lines.add(TaskThreeRunner.csv(TaskThreeRunner.ACO, config.series(), config.label(),
                seed, iteration.number(), evaluations, iteration.best().value(),
                iteration.average(), iteration.record().value(),
                iteration.diversity(instance.size())));
        }
        final ColonySettings settings = config.settings();
        return new Run(lines, TaskThreeRunner.csv(instance.name(), TaskThreeRunner.ACO,
            config.series(), config.label(), settings.ants(), settings.alpha(), settings.beta(),
            settings.evaporation(), settings.floor(), settings.reinforcement(), seed, best,
            found, instance.optimum()), best);
    }

    // the answer of the GA is the best feasible individual of all generations
    private Run genetic(final KnapsackInstance instance, final RunConfig config,
        final long seed) {
        final Iterator<EvolutionResult> generations = config.engine(instance, seed).stream()
            .limit(config.generations() + 1L)
            .iterator();
        final List<String> lines = new ArrayList<>(config.generations() + 1);
        double best = 0;
        long found = 0;
        while (generations.hasNext()) {
            final EvolutionResult result = generations.next();
            final long evaluations = config.evaluations(result.generation());
            final Optional<Individual> feasible = result.bestFeasible();
            if (feasible.isPresent() && feasible.get().fitness() > best) {
                best = feasible.get().fitness();
                found = evaluations;
            }
            lines.add(TaskThreeRunner.csv(TaskThreeRunner.GA, config.series(), config.label(),
                seed, result.generation(), evaluations,
                feasible.map(Individual::fitness).map(String::valueOf).orElse(""),
                result.averageFitness(), TaskThreeRunner.positive(best), result.diversity()));
        }
        return new Run(lines, TaskThreeRunner.csv(instance.name(), TaskThreeRunner.GA,
            config.series(), config.label(), config.populationSize(), "", "", "", "", "", seed,
            best, found, instance.optimum()), best);
    }

    // 0 = no feasible solution yet: empty cell, not a gap of 100 %
    private static String positive(final double value) {
        final String text;
        if (value > 0) {
            text = String.valueOf(value);
        } else {
            text = "";
        }
        return text;
    }

    private static PrintWriter open(final Path file) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(file));
    }

    private static String csv(final Object... cells) {
        return Arrays.stream(cells).map(String::valueOf).collect(Collectors.joining(","));
    }

    // history lines and the row of runs.csv of one run
    private record Run(List<String> history, String summary, double best) {

        void write(final PrintWriter historyFile, final PrintWriter summaryFile) {
            this.history.forEach(historyFile::println);
            summaryFile.println(this.summary);
        }
    }
}
