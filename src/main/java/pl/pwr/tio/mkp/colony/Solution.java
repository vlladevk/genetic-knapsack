package pl.pwr.tio.mkp.colony;

import java.util.List;

// Finished solution of one ant: the parts it took and the value. Always feasible.
public record Solution(List<Integer> parts, double value) {

    public Solution {
        parts = List.copyOf(parts);
    }

    public Solution(final Partial partial) {
        this(partial.parts(), partial.value());
    }

    // the better of the two; this one if they are equal
    public Solution better(final Solution other) {
        final Solution result;
        if (other.value > this.value) {
            result = other;
        } else {
            result = this;
        }
        return result;
    }
}
