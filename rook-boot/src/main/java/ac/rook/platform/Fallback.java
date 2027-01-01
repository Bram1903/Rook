/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Fallback<C> {

    private final List<C> choices;

    public Fallback(List<C> choices) {
        this.choices = List.copyOf(choices);
    }

    public <T> T request(Request<C, T> request) throws IOException {
        List<IOException> failures = new ArrayList<>();
        for (C choice : choices) {
            try {
                return request.send(choice);
            } catch (IOException failure) {
                failures.add(failure);
            }
        }
        throw failures.size() == 1 ? failures.getFirst() : combined(failures);
    }

    private static IOException combined(List<IOException> failures) {
        String message =
                failures.stream().map(IOException::getMessage).distinct().collect(Collectors.joining(", "));
        Optional<Duration> delay =
                failures.stream().flatMap(Fallback::retryDelay).max(Comparator.naturalOrder());
        IOException combined = delay.map(wait -> PlatformException.temporary(message, wait))
                .orElseGet(() -> PlatformException.permanent(message));
        failures.forEach(combined::addSuppressed);
        return combined;
    }

    private static Stream<Duration> retryDelay(IOException failure) {
        return failure instanceof PlatformException platform ? platform.retryDelay().stream() : Stream.empty();
    }

    public interface Request<C, T> {

        T send(C choice) throws IOException;
    }
}
