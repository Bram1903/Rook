/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message;

public record NoticeText(Message outdatedMarlow) {

    public static final NoticeText DEFAULT =
            new NoticeText(Message.of("<click:open_url:'https://modrinth.com/mod/marlow-crystal-optimizer'><notice>"
                    + "Marlow's Crystal Optimizer is outdated. Click to update to 2.0.0 or later."));
}
