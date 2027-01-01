/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.player.list;

import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.plugin.api.user.PaperRookUsers;

import java.util.List;

public record PlayerRows(RookUsers users) {

    public List<PlayerRow> online() {
        return users.online().stream().map(PlayerRows::row).toList();
    }

    public static PlayerRow row(RookUser user) {
        return PlayerRow.of(user, PaperRookUsers.onlineTime(user));
    }
}
