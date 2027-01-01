/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.id;

import ac.rook.protocol.codec.constant.NullableSparseConstantCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public final class ConstantIds<T> {
    private final List<Span<T>> spans = new ArrayList<>();

    public ConstantIds<T> add(T constant, int id, Release first) {
        spans.add(new Span<>(constant, id, first, null));
        return this;
    }

    public ConstantIds<T> add(T constant, int id, Release first, Release last) {
        if (last.compareTo(first) < 0) {
            throw new IllegalArgumentException(
                    "Expected " + constant + " to end at " + first + " or later but got " + last);
        }
        spans.add(new Span<>(constant, id, first, last));
        return this;
    }

    public List<Release> changes() {
        TreeSet<Release> changes = new TreeSet<>();
        for (Span<T> span : spans) {
            changes.add(span.first());
            Release after = span.after();
            if (after != null) {
                changes.add(after);
            }
        }
        return List.copyOf(changes);
    }

    public Map<Integer, T> at(Release release) {
        Map<Integer, T> byId = new HashMap<>();
        List<T> numbered = new ArrayList<>();
        for (Span<T> span : spans) {
            if (!span.has(release)) {
                continue;
            }
            T before = byId.put(span.id(), span.constant());
            if (before != null || numbered.contains(span.constant())) {
                throw new IllegalStateException(
                        "Duplicate id " + span.id() + " or constant " + span.constant() + " in " + release);
            }
            numbered.add(span.constant());
        }
        return Map.copyOf(byId);
    }

    public NullableCodec<T> codec(NumberCodec id, Release release) {
        return new NullableSparseConstantCodec<>(id, at(release));
    }

    private record Span<T>(
            T constant, int id, Release first, @Nullable Release last) {

        boolean has(Release release) {
            return release.compareTo(first) >= 0 && (last == null || release.compareTo(last) <= 0);
        }

        @Nullable
        Release after() {
            if (last == null) {
                return null;
            }
            List<Release> all = Release.all();
            int next = all.indexOf(last) + 1;
            return next < all.size() ? all.get(next) : null;
        }
    }
}
