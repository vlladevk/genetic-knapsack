package pl.pwr.tio.mkp.colony;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// One ant (mrówka) builds one solution, part by part: from the parts that can still be
// added, pick one with the roulette, chance ~ attractiveness; stop when nothing fits.
// Not added parts never become possible later (capacities only shrink), so the list
// of candidates only gets shorter.
final class Ant {

    private final Task task;

    Ant(final Task task) {
        this.task = task;
    }

    // attractiveness[j] = tau_j^alpha * eta_j^beta, the same for all ants of one iteration
    Solution build(final double[] attractiveness, final Random random) {
        final Partial partial = this.task.start();
        final List<Integer> candidates = new ArrayList<>(this.task.components());
        for (int part = 0; part < this.task.components(); ++part) {
            candidates.add(part);
        }
        candidates.removeIf(part -> !partial.accepts(part));
        while (!candidates.isEmpty()) {
            final double[] sectors = new double[candidates.size()];
            for (int idx = 0; idx < sectors.length; ++idx) {
                sectors[idx] = attractiveness[candidates.get(idx)];
            }
            partial.add(candidates.get(new Roulette(sectors).spin(random)));
            candidates.removeIf(part -> !partial.accepts(part));
        }
        return new Solution(partial);
    }
}
