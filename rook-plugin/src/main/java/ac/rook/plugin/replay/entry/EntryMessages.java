/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.entry;

import ac.rook.api.replay.RookReplay;
import org.bukkit.entity.Player;

// of a player who opened or joined it by themselves
public record EntryMessages(Player player) implements EntryListener {

    @Override
    public void entered(RookReplay replay) {}

    @Override
    public void failed(ReplayDenial denial) {
        player.sendMessage(denial.message());
    }

    @Override
    public void ended() {}
}
