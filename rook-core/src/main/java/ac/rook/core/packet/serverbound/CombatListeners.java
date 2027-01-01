/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.hit.HitKind;
import ac.rook.core.player.action.click.UseStep;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.user.attachment.Attachment;

public final class CombatListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public CombatListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(
                players,
                Play.Serverbound.ATTACK,
                (packet, player, context) -> attack(packet, packet.entityId(), player, context));
        listeners.listen(players, Play.Serverbound.INTERACT, (packet, player, context) -> {
            player.trackers().inventory().ensureSlotSent();
            player.trackers().inventory().interact(packet);
            if (Interact.Action.ATTACK.equals(packet.action())) {
                attack(packet, packet.entityId(), player, context);
            } else {
                player.trackers().attack().interact(packet, context.nanos());
                UseStep use =
                        Interact.Action.INTERACT_AT.equals(packet.action()) ? UseStep.INTERACT_AT : UseStep.INTERACT;
                boolean overClickLimit = player.clickLimit().cancelsUse(use, packet.hand(), context.nanos());
                checkAndHold(packet, packet.entityId(), player, context, HitKind.INTERACT, overClickLimit);
            }
        });
    }

    private static void attack(ServerboundPacket packet, int target, RookPlayer player, ListenContext context) {
        player.trackers().inventory().ensureSlotSent();
        player.trackers().attack().attack(target, context.nanos());
        player.trackers().combat().attack(target, context.nanos());
        player.trackers().attackStrength().attack(target);
        player.trackers().dig().attack();
        boolean overClickLimit = player.clickLimit().cancelsAttack(context.nanos());
        checkAndHold(packet, target, player, context, HitKind.ATTACK, overClickLimit);
        player.trackers().crystal().attack(target);
    }

    private static void checkAndHold(
            ServerboundPacket packet,
            int target,
            RookPlayer player,
            ListenContext context,
            HitKind kind,
            boolean overClickLimit) {
        player.packetCancels().startHold(context.serial());
        player.checks().packet(packet, context.nanos());
        CancelReason reason =
                overClickLimit ? CancelReason.of(Limit.CLICKS) : kind.of(player).cancelledBy(target);
        if (reason != null) {
            player.packetCancels().cancel(kind.mitigation(), packet, reason, context);
            return;
        }
        player.packetCancels().cancelOrWait(kind.mitigation(), packet, context);
    }
}
