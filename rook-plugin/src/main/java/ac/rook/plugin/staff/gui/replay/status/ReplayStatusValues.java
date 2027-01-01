/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay.status;

import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.config.mod.ModConfig;
import ac.rook.core.config.mod.ModKey;
import ac.rook.core.replay.scene.status.PlayerStatus;
import ac.rook.core.replay.world.session.client.RecordedClient;

import java.util.List;
import java.util.Set;

record ReplayStatusValues(PlayerStatus player, List<String> mods) {

    static ReplayStatusValues of(PlayerStatus player, ModConfig config) {
        RecordedClient client = player.client();
        Set<ModKey> known = client.keys().known();
        List<String> mods = config.mods().stream()
                .filter(mod -> mod.matches(client.channels(), known, client.modIds()))
                .map(ListedMod::name)
                .toList();
        return new ReplayStatusValues(player, mods);
    }
}
