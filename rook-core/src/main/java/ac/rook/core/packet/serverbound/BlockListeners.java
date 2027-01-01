/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.click.UseStep;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.user.attachment.Attachment;
import org.jspecify.annotations.Nullable;

public final class BlockListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public BlockListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(players, Play.Serverbound.SWING, (packet, player, context) -> {
            player.trackers().dig().swing(packet);
            player.trackers().attackStrength().mayHaveReset();
            player.packetCancels().startHold(context.serial());
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        listeners.listen(players, Play.Serverbound.PUNCH, (packet, player, context) -> {
            player.trackers().dig().punch();
            player.trackers().attackStrength().mayHaveReset();
            player.packetCancels().startHold(context.serial());
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.USE_ITEM_ON, BlockListeners::useItemOn);
        listeners.listen(players, Play.Serverbound.PLAYER_ACTION, BlockListeners::playerAction);
    }

    private static void useItemOn(UseItemOn packet, RookPlayer player, ListenContext context) {
        Limit limit = limitOnClick(packet, player, context.nanos());
        if (player.world().predictions().full()) {
            cancelUnread(packet, Limit.CLICKS, player, context);
            return;
        }
        if (player.unloadedChunkClicks().cancels(packet, context.nanos())) {
            cancelUnread(packet, Limit.UNLOADED_CHUNK, player, context);
            return;
        }
        player.trackers().inventory().ensureSlotSent();
        player.itemUses().useItemOn(player.inventory().itemInHand(packet.hand()));
        player.trackers().dig().use(packet.hand());
        BlockHit hit = player.trackers().blockHit().useItemOn(packet);
        player.trackers().food().useItemOn(packet);
        player.trackers().world().useItemOn(packet, hit);
        player.trackers().crystal().predicted(packet.sequence());
        player.trackers().inventory().useItemOn(packet);
        player.packetCancels().startHold(context.serial());
        player.checks().packet(packet, context.nanos());
        player.packetCancels().blockResync().useItemOn(packet, context.serial());
        if (limit == null && player.connectionLimits().placements().cancels(packet.sequence(), context.nanos())) {
            limit = Limit.GHOST_PLACEMENT;
        }
        if (limit != null) {
            player.packetCancels().cancel(MitigationType.BLOCK_PLACE, packet, CancelReason.of(limit), context);
        } else {
            player.packetCancels().cancelOrWait(MitigationType.BLOCK_PLACE, packet, context);
        }
    }

    private static void playerAction(PlayerAction packet, RookPlayer player, ListenContext context) {
        if (player.unloadedChunkClicks().cancels(packet, context.nanos())) {
            cancelUnread(packet, player, context);
            return;
        }
        boolean unpredicted = PlayerActions.breaks(packet.action())
                && player.world().predictions().full();
        player.trackers().blockHit().playerAction(packet);
        player.trackers().attackStrength().playerAction(packet);
        player.trackers().dig().playerAction(packet);
        player.trackers().world().playerAction(packet);
        player.trackers().crystal().predicted(packet.sequence());
        player.trackers().spinAttack().playerAction(packet);
        if (PlayerAction.Action.STAB.equals(packet.action())) {
            player.trackers().attackStrength().attack();
        }
        player.trackers().inventory().playerAction(packet);
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(packet.action())) {
            player.itemUses().releaseUseItem();
        }
        player.packetCancels().startHold(context.serial());
        player.checks().packet(packet, context.nanos());
        if (PlayerActions.breaks(packet.action())) {
            player.packetCancels().blockResync().destroyBlock(packet, context.serial());
        }
        MitigationType mitigation = mitigation(packet.action());
        if (overClickLimit(packet.action(), player, context.nanos()) || unpredicted) {
            player.packetCancels().cancel(mitigation, packet, CancelReason.of(Limit.CLICKS), context);
        } else if (mitigation != null) {
            player.packetCancels().cancelOrWait(mitigation, packet, context);
        } else if (PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND.equals(packet.action())) {
            player.packetCancels().cancelIfMitigated(MitigationType.INVENTORY_CLICK, packet, context);
        } else if (PlayerActions.drops(packet.action())) {
            player.packetCancels().cancelDrop(packet, context);
        }
    }

    private static void cancelUnread(UseItemOn packet, Limit limit, RookPlayer player, ListenContext context) {
        player.world().predictionSequence().predicted(packet.sequence());
        player.checks().sent(packet);
        player.packetCancels().startHold(context.serial());
        player.packetCancels().blockResync().useItemOn(packet, context.serial());
        player.packetCancels().cancel(MitigationType.BLOCK_PLACE, packet, CancelReason.of(limit), context);
    }

    private static void cancelUnread(PlayerAction packet, RookPlayer player, ListenContext context) {
        if (PlayerActions.breaks(packet.action())) {
            player.world().predictionSequence().predicted(packet.sequence());
            player.packetCancels().blockResync().destroyBlock(packet, context.serial());
        }
        player.trackers().dig().cancelled(packet);
        player.checks().sent(packet);
        player.packetCancels().startHold(context.serial());
        player.packetCancels()
                .cancel(MitigationType.BLOCK_BREAK, packet, CancelReason.of(Limit.UNLOADED_CHUNK), context);
    }

    private static boolean overClickLimit(PlayerAction.Action action, RookPlayer player, long nanos) {
        if (PlayerAction.Action.STAB.equals(action)) {
            return player.clickLimit().cancelsAttack(nanos);
        }
        return PlayerAction.Action.START_DESTROY_BLOCK.equals(action)
                && player.clickLimit().cancelsDigStart(nanos);
    }

    private static @Nullable MitigationType mitigation(PlayerAction.Action action) {
        if (PlayerActions.breaks(action)) {
            return MitigationType.BLOCK_BREAK;
        }
        if (PlayerAction.Action.STAB.equals(action)) {
            return MitigationType.ATTACK;
        }
        return PlayerAction.Action.RELEASE_USE_ITEM.equals(action) ? MitigationType.ITEM_USE : null;
    }

    private static @Nullable Limit limitOnClick(UseItemOn packet, RookPlayer player, long nanos) {
        if (player.clickLimit().cancelsUse(UseStep.USE_ITEM_ON, packet.hand(), nanos)) {
            return Limit.CLICKS;
        }
        if (player.connectionLimits().slots().cancels(packet, nanos)) {
            return Limit.SLOT_DESYNC;
        }
        return player.connectionLimits().placements().cancelsOnDenied(packet, nanos) ? Limit.GHOST_PLACEMENT : null;
    }
}
