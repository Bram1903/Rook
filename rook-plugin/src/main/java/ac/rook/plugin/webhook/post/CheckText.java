/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.api.check.RookCheck;

import java.util.Locale;

public final class CheckText {

    private CheckText() {}

    public static String category(RookCheck check) {
        return check.category().name().toLowerCase(Locale.ROOT);
    }

    public static String details(String reason, String details) {
        return reason.isEmpty() || details.isEmpty() ? reason + details : reason + ": " + details;
    }
}
