/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.clientbound;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.EmptySwings;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.user.attachment.Attachment;

public final class EntityListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public EntityListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.after(players, Play.Clientbound.PLAYER_INFO_UPDATE, (packet, player, context) -> {
            player.trackers().velocity().playerInfoUpdate(packet, context);
            player.playerInfos().playerInfoUpdate(packet, context);
            player.trackers().abilities().playerInfoUpdate();
        });
        listeners.after(
                players,
                Play.Clientbound.PLAYER_INFO_REMOVE,
                (packet, player, context) -> player.playerInfos().playerInfoRemove(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_PLAYER_TEAM,
                (packet, player, context) -> player.teams().setPlayerTeam(packet, context));
        listeners.after(players, Play.Clientbound.ADD_ENTITY, (packet, player, context) -> {
            player.trackers().entity().addEntity(packet, context);
            player.trackers().fishingHook().addEntity(packet, context);
            player.trackers().fireworkRocket().addEntity(packet, context);
            player.trackers().mount().addEntity(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.MOVE_ENTITY_POS,
                (packet, player, context) -> player.trackers().entityMove().moveEntityPosition(packet, context));
        listeners.after(
                players,
                Play.Clientbound.MOVE_ENTITY_POS_ROT,
                (packet, player, context) ->
                        player.trackers().entityMove().moveEntityPositionRotation(packet, context));
        listeners.after(
                players,
                Play.Clientbound.MOVE_ENTITY_ROT,
                (packet, player, context) -> player.trackers().entityMove().moveEntityRotation(packet, context));
        listeners.after(
                players,
                Play.Clientbound.ENTITY_POSITION_SYNC,
                (packet, player, context) -> player.trackers().entityMove().entityPositionSync(packet, context));
        listeners.after(players, Play.Clientbound.TELEPORT_ENTITY, (packet, player, context) -> {
            player.trackers().position().teleportEntity(packet, context);
            player.trackers().entityMove().teleportEntity(packet, context);
            player.trackers().vehicleUpdate().teleportEntity(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.MOVE_MINECART_ALONG_TRACK,
                (packet, player, context) -> player.trackers().entityMove().moveMinecartAlongTrack(packet, context));
        listeners.after(players, Play.Clientbound.REMOVE_ENTITIES, (packet, player, context) -> {
            player.trackers().entity().removeEntities(packet, context);
            player.trackers().fishingHook().removeEntities(packet, context);
            player.trackers().fireworkRocket().removeEntities(packet, context);
        });
        listeners.after(players, Play.Clientbound.SET_ENTITY_DATA, (packet, player, context) -> {
            player.trackers().flags().setEntityData(packet, context);
            player.trackers().health().setEntityData(packet, context);
            player.trackers().attribute().setEntityData(packet, context);
            player.trackers().inventory().setEntityData(packet, context);
            player.trackers().entityData().setEntityData(packet, context);
            player.trackers().fishingHook().setEntityData(packet, context);
            player.trackers().fireworkRocket().setEntityData(packet, context);
            player.trackers().spinAttack().setEntityData(packet, context);
            player.trackers().mount().setEntityData(packet, context);
        });
        listeners.after(players, Play.Clientbound.SET_EQUIPMENT, (packet, player, context) -> {
            player.trackers().mount().setEquipment(packet, context);
            player.trackers().inventory().setEquipment(packet, context);
        });
        listeners.after(players, Play.Clientbound.SET_ENTITY_MOTION, (packet, player, context) -> {
            player.trackers().velocity().setEntityMotion(packet, context);
            player.trackers().entityMove().setEntityMotion(packet, context);
            player.trackers().vehicleUpdate().setEntityMotion(packet, context);
        });
        listeners.after(players, Play.Clientbound.ADD_ENTITY_MOTION, (packet, player, context) -> {
            player.trackers().velocity().addEntityMotion(packet, context);
            player.trackers().entityMove().addEntityMotion(packet, context);
            player.trackers().vehicleUpdate().addEntityMotion(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.PROJECTILE_POWER,
                (packet, player, context) -> player.trackers().entityMove().projectilePower(packet, context));
        listeners.after(players, Play.Clientbound.UPDATE_ATTRIBUTES, (packet, player, context) -> {
            player.trackers().attribute().updateAttributes(packet, context);
            player.trackers().entityData().updateAttributes(packet, context);
            player.trackers().mount().updateAttributes(packet, context);
        });
        listeners.after(players, Play.Clientbound.ANIMATE, (packet, player, context) -> {
            player.trackers().entityData().animate(packet, context);
            player.trackers().flags().animate(packet, context);
            queueSwing(packet, player, context);
        });
        listeners.after(players, Play.Clientbound.ENTITY_EVENT, (packet, player, context) -> {
            player.trackers().food().entityEvent(packet, context);
            player.trackers().stew().entityEvent(packet, context);
            player.operatorHistory().entityEvent(packet, context);
            player.trackers().inventory().entityEvent(packet, context);
            player.trackers().entityData().entityEvent(packet, context);
            player.trackers().velocity().entityEvent(packet, context);
            player.trackers().ravager().entityEvent(packet, context);
            player.trackers().fishingHook().entityEvent(packet, context);
            player.trackers().vehicleUpdate().entityEvent(packet, context);
        });
        listeners.after(players, Play.Clientbound.SET_PASSENGERS, (packet, player, context) -> {
            boolean certainlyOff = player.vehicle().riding().isFalse();
            player.trackers().passengers().setPassengers(packet, context);
            player.mitigations().setbacks().mounted(certainlyOff, context.nanos());
        });
    }

    private static void queueSwing(Animate packet, RookPlayer player, AfterContext context) {
        boolean swings = Animate.Action.SWING_MAIN_HAND.equals(packet.action())
                || Animate.Action.SWING_OFF_HAND.equals(packet.action());
        if (swings && player.isOwn(packet.entityId(), context)) {
            EmptySwings emptySwings = player.tickOrder().emptySwings();
            player.queueToPrePing(() -> emptySwings.serverSwings(1));
            player.queueToPostPing(() -> emptySwings.serverSwings(-1));
        }
    }
}
