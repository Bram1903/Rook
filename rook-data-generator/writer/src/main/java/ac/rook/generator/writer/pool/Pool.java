package ac.rook.generator.writer.pool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Pool<T> {
    private final Map<T, Integer> numbers = new HashMap<>();
    private final List<T> values = new ArrayList<>();

    public int add(T value) {
        Integer number = numbers.putIfAbsent(value, values.size());
        if (number != null) {
            return number;
        }
        values.add(value);
        return values.size() - 1;
    }

    public int numberOf(T value) {
        return Objects.requireNonNull(numbers.get(value), () -> value + " is in no release so far");
    }

    public List<T> values() {
        return Collections.unmodifiableList(values);
    }

    public int size() {
        return values.size();
    }
}
