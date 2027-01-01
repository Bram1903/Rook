/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

public record DisconnectText(Message mod) {

    public static final DisconnectText DEFAULT =
            new DisconnectText(Message.of("<notice><rk_mod> is not allowed on this server. Remove it to join."));
}
