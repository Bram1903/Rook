/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Protocol implements Comparable<Protocol> {
    private static final @Nullable Protocol[] BY_NUMBER = byNumber();

    private final int number;
    private final List<Release> releases;

    private Protocol(int number, List<Release> releases) {
        this.number = number;
        this.releases = releases;
    }

    public static Protocol of(int number) {
        if (number >= 0 && number < BY_NUMBER.length) {
            Protocol protocol = BY_NUMBER[number];
            if (protocol != null) {
                return protocol;
            }
        }
        return new Protocol(number, List.of());
    }

    private static @Nullable Protocol[] byNumber() {
        List<Release> all = Release.all();
        int maxNumber = all.getLast().protocolNumber();
        @Nullable Protocol[] protocols = new Protocol[maxNumber + 1];
        int first = 0;
        while (first < all.size()) {
            int number = all.get(first).protocolNumber();
            int end = first;
            while (end < all.size() && all.get(end).protocolNumber() == number) {
                end++;
            }
            protocols[number] = new Protocol(number, List.copyOf(all.subList(first, end)));
            first = end;
        }
        return protocols;
    }

    public int number() {
        return number;
    }

    public boolean supported() {
        return !releases.isEmpty();
    }

    public List<Release> releases() {
        return releases;
    }

    public @Nullable Release newest() {
        return releases.isEmpty() ? null : releases.getLast();
    }

    public boolean isAtLeast(Release release) {
        return number >= release.protocolNumber();
    }

    public boolean isBefore(Release release) {
        return number < release.protocolNumber();
    }

    public boolean isAfter(Release release) {
        return number > release.protocolNumber();
    }

    @Override
    public int compareTo(Protocol other) {
        return Integer.compare(number, other.number);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Protocol protocol && protocol.number == number;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(number);
    }

    @Override
    public String toString() {
        return "protocol " + number;
    }
}
