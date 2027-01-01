/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.client;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.config.mod.ModAction;
import ac.rook.core.player.RookPlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Mod implements TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Mod", "Joined with a mod listed in mods.yml")
            .alertAt(1, 1);

    // the server has read the player's permissions by then
    private static final int JOIN_TICKS = 20;

    private final Set<String> flagged = new HashSet<>();
    private List<ListedMod> previous = List.of();
    private int ticks;

    @Override
    public void tickEnd(RookPlayer player) {
        ticks = Math.min(ticks + 1, JOIN_TICKS);
        List<ListedMod> found = player.mods().found();
        if (ticks < JOIN_TICKS || found == previous) {
            return;
        }
        previous = found;
        for (ListedMod mod : found) {
            if (mod.action() != ModAction.SILENT && !player.mods().leftAlone(mod) && flagged.add(mod.name())) {
                flag(player, mod);
            }
        }
    }

    private void flag(RookPlayer player, ListedMod mod) {
        int level = flag(player, mod.name(), "");
        if (level > 0 && mod.action() == ModAction.DISCONNECT) {
            player.violations().disconnect(INFO, mod, level, player.checks().nanos());
        }
    }
}
