/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener;

import ac.rook.plugin.mitigation.MitigatedPlayers;
import ac.rook.plugin.mitigation.listener.action.AttackDamageListener;
import ac.rook.plugin.mitigation.listener.action.BlockListener;
import ac.rook.plugin.mitigation.listener.action.EntityInteractListener;
import ac.rook.plugin.mitigation.listener.action.HitListener;
import ac.rook.plugin.mitigation.listener.action.ItemUseListener;
import ac.rook.plugin.mitigation.listener.action.ShieldListener;
import ac.rook.plugin.mitigation.listener.state.AttackCooldownListener;
import ac.rook.plugin.mitigation.listener.state.GlideListener;
import ac.rook.plugin.mitigation.listener.state.InventoryListener;
import ac.rook.plugin.mitigation.listener.state.RegenerationListener;
import ac.rook.plugin.mitigation.listener.state.RideListener;
import ac.rook.plugin.mitigation.listener.state.SlotListener;
import ac.rook.plugin.mitigation.listener.state.SprintListener;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.List;

public final class MitigationListeners {

    private MitigationListeners() {}

    public static List<Listener> of(Plugin plugin, MitigatedPlayers players) {
        return List.of(
                new AttackCooldownListener(),
                new AttackDamageListener(players),
                new ShieldListener(plugin, players),
                new EntityInteractListener(players),
                new ItemUseListener(players),
                new SlotListener(players),
                new SprintListener(plugin, players),
                new RegenerationListener(players),
                new InventoryListener(players),
                new BlockListener(players),
                new GlideListener(players),
                new RideListener(players),
                new HitListener(players));
    }
}
