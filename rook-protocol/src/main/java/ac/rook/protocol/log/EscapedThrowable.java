/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.log;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

final class EscapedThrowable extends Throwable {
    private final String description;

    private EscapedThrowable(String description, @Nullable Throwable cause) {
        super(description, cause, true, true);
        this.description = description;
    }

    static Throwable of(Throwable thrown, ControlCharacters characters) {
        if (clean(thrown, characters, identitySet())) {
            return thrown;
        }
        return escaped(thrown, characters, identitySet());
    }

    private static Set<Throwable> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private static boolean clean(Throwable thrown, ControlCharacters characters, Set<Throwable> seen) {
        if (!seen.add(thrown)) {
            return true;
        }
        if (!characters.clean(String.valueOf(thrown))) {
            return false;
        }
        Throwable cause = thrown.getCause();
        if (cause != null && !clean(cause, characters, seen)) {
            return false;
        }
        for (Throwable suppressed : thrown.getSuppressed()) {
            if (!clean(suppressed, characters, seen)) {
                return false;
            }
        }
        return true;
    }

    private static EscapedThrowable escaped(Throwable thrown, ControlCharacters characters, Set<Throwable> seen) {
        seen.add(thrown);
        Throwable cause = thrown.getCause();
        EscapedThrowable escaped = new EscapedThrowable(
                characters.escape(String.valueOf(thrown)),
                cause == null || seen.contains(cause) ? null : escaped(cause, characters, seen));
        escaped.setStackTrace(thrown.getStackTrace());
        for (Throwable suppressed : thrown.getSuppressed()) {
            if (!seen.contains(suppressed)) {
                escaped.addSuppressed(escaped(suppressed, characters, seen));
            }
        }
        return escaped;
    }

    @Override
    @SuppressWarnings("OverrideThrowableToString")
    public String toString() {
        return description;
    }
}
