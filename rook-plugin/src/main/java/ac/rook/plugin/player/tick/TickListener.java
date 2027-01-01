/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.tick;

import ac.rook.plugin.runtime.PacketClock;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import com.destroystokyo.paper.event.server.ServerTickStartEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class TickListener implements Listener {

    private final TickDispatcher dispatcher;

    public TickListener(TickDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onServerTickStart(ServerTickStartEvent event) {
        long nanos = PacketClock.nanos();
        dispatcher.dispatch(nanos, player -> player.serverTicks().serverTickStart(nanos, PacketClock.nanos()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerTickEnd(ServerTickEndEvent event) {
        long nanos = PacketClock.nanos();
        dispatcher.dispatch(nanos, player -> player.serverTicks().serverTickEnd(nanos));
    }
}
