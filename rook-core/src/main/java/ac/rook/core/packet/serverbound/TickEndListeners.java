/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.attachment.Attachment;

public final class TickEndListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public TickEndListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(players, Play.Serverbound.CLIENT_TICK_END, (packet, player, context) -> {
            player.trackers().position().endAccept();
            player.ticks().tickEnd(context.nanos());
            player.world().border().tickEnd(context.nanos());
            player.latency().tickEnd(context.nanos());
            player.connectionLimits().tickEnd(context.nanos());
            player.clickLimit().tickEnd(context.nanos());
            if (player.clientLoad().loaded().isTrue()) {
                player.trackers().rotation().repeatUnsent();
            }
            player.trackers().dig().tickEnd();
            player.trackers().attack().tickEnd(context.nanos());
            player.trackers().blockHit().tickEnd(context.nanos());
            player.ticks().entitiesTicked();
            player.trackers().dig().entitiesTicked();
            player.trackers().world().resolveLooks();
            player.trackers().inventory().updateUsingItem();
            boolean attacked = player.attacks().sent() > 0;
            player.trackers().flags().updateSprinting(attacked);
            player.trackers().attribute().updateSprinting(player.flags());
            player.trackers().mods().tickEnd(context.nanos());
            player.checks().tickEnd(context.nanos());
            player.packetCancels().cancelMitigated(context.nanos());
            player.trackers().simulation().tickEnd();
            player.trackers().world().entitiesTicked();
            player.teleports().simulated();
            player.connectionLimits().tickSimulated(context.nanos());
            player.unloadedChunkLimit().tickSimulated();
            player.checks().tickSimulated(context.nanos());
            player.deniedPlacementLimit().tickSimulated(context.nanos());
            player.deniedGlideLimit().tickSimulated(context.nanos());
            player.loadingPushLimit().tickSimulated(context.nanos());
            player.mitigations().cameraReturn().tickSimulated(context.nanos());
            player.checks().packet(packet, context.nanos());
            player.ticks().runQueued();
            player.packetCancels().tickEnd(context.serial(), context.nanos());
            player.trackers().flags().tickEnd();
            player.trackers().attribute().tickEnd();
            player.trackers().abilities().tickEnd();
            player.trackers().input().tickEnd();
            player.trackers().attackStrength().tickEnd();
            player.trackers().inventory().tickEnd();
            player.trackers().spinAttack().tickEnd();
            player.trackers().clientLoad().tickEnd(player.positions().movesThisTick() > 0);
            player.trackers().position().tickEnd(simulatedOnFoot(player));
            player.trackers().rotation().tickEnd();
            player.trackers().world().tickEnd();
            player.trackers().vehicleMove().tickEnd(ridden(player));
            player.trackers().velocity().tickEnd();
            player.entities().tickEnd(player.world().moving());
            player.trackers().vehicleUpdate().tickEnd();
            player.trackers().pick().tickEnd();
            player.itemUses().tickEnd();
        });
    }

    // a new player sends its position in the first tick it plays, and does not play while the level loads
    private static boolean simulatedOnFoot(RookPlayer player) {
        Tick tick = player.simulation().result().tick();
        return !tick.spawn().newPlayer()
                && tick.otherCamera().isFalse()
                && tick.removed().isFalse()
                && player.vehicle().riding().isFalse();
    }

    // a client on its loading screen reads no keys, and a boat past its simulation distance stands still
    private static boolean ridden(RookPlayer player) {
        return player.clientLoad().loaded().isTrue()
                && player.simulation().result().tick().vehicle().ticked().isTrue();
    }
}
