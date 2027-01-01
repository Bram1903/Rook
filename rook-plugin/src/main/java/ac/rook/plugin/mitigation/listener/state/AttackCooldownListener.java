/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.listener.state;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageAbortEvent;

// MultiPlayerGameMode.stopDestroyBlock resets the cooldown on the client alone. Without this the server deals a full
// hit for which the client does not slow the player down
public final class AttackCooldownListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockDamageAbort(BlockDamageAbortEvent event) {
        event.getPlayer().resetCooldown();
    }
}
