package pl.pwr.tio.mkp.colony;

import java.util.List;

// Solution under construction (rozwiązanie częściowe). It is always feasible:
// an ant adds only parts that are accepted.
public interface Partial {

    // false if the part is already in, or if adding it would break a constraint
    boolean accepts(int part);

    void add(int part);

    // parts added so far, in the order they were added
    List<Integer> parts();

    // objective function (funkcja celu); higher is better
    double value();
}
