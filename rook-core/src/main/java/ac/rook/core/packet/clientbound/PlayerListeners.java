/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.clientbound;

import ac.rook.core.mitigation.setback.CameraReturn;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.mod.ForgeClient;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.user.attachment.Attachment;

public final class PlayerListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public PlayerListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.after(players, Play.Clientbound.LOGIN, (packet, player, context) -> {
            player.transactions().login(context);
            player.connectionLimits().pausedConnection().login();
            player.signEditors().login(context);
            player.chunkBatches().login(context);
            player.keepAlives().login(context);
            player.trackers().world().login(packet, context);
            player.level().login(packet, context);
            player.ticks().login(context);
            player.trackers().position().login(context);
            player.trackers().rotation().newPlayer(context);
            player.playerInfos().login(context);
            player.trackers().gameMode().spawn(packet.commonPlayerSpawnInfo(), context);
            player.trackers().attribute().login(context);
            player.trackers().effects().newPlayer(context);
            player.trackers().stew().newPlayer(context);
            player.trackers().food().newPlayer(context);
            player.trackers().health().login(packet, context);
            player.trackers().input().login(context);
            player.trackers().flags().login(context);
            player.teams().login(context);
            player.trackers().inventory().newPlayer(context);
            player.inventory().cooldowns().newPlayer(context);
            player.trackers().dig().newPlayer(context);
            player.trackers().attackStrength().newPlayer();
            player.trackers().simulation().newPlayer(context, false);
            player.trackers().inventory().login(context);
            player.trackers().clientLoad().login(context);
            player.trackers().spinAttack().login(context);
            player.trackers().combat().newPlayer(context);
            player.trackers().mods().login(context);
        });
        listeners.after(players, Play.Clientbound.RESPAWN, (packet, player, context) -> {
            boolean keepsLastSent = ForgeClient.keepsLastSent(player.user());
            player.level().respawn(packet, context);
            player.playerInfos().respawn(context);
            player.trackers().gameMode().spawn(packet.commonPlayerSpawnInfo(), context);
            player.trackers().attribute().respawn(packet, context);
            player.trackers().effects().newPlayer(context);
            player.trackers().stew().newPlayer(context);
            player.trackers().food().newPlayer(context);
            player.trackers().health().respawn(packet, context);
            player.trackers().input().respawn(packet, context);
            player.trackers().position().respawn(keepsLastSent, context);
            player.trackers().flags().respawn(packet, keepsLastSent, context);
            player.trackers().vehicle().respawn(context);
            player.trackers().passengers().respawn(context);
            player.trackers().rotation().respawn(keepsLastSent, context);
            player.trackers().inventory().newPlayer(context);
            player.inventory().cooldowns().newPlayer(context);
            player.trackers().dig().newPlayer(context);
            player.trackers().attackStrength().newPlayer();
            player.trackers()
                    .simulation()
                    .newPlayer(context, packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA));
            player.trackers().clientLoad().respawn(context);
            player.trackers().spinAttack().respawn(packet, context);
            player.trackers().combat().newPlayer(context);
            player.mitigations().cameraReturn().newPlayer();
            player.trackers().mods().respawn(context);
        });
        listeners.listen(players, Play.Clientbound.SET_CAMERA, (packet, player, context) -> {
            CameraReturn cameraReturn = player.mitigations().cameraReturn();
            if (packet.entityId() != player.user().entityId()) {
                cameraReturn.otherCamera();
            } else if (cameraReturn.holds(context.nanos())) {
                context.cancel();
            }
        });
        listeners.after(
                players,
                Play.Clientbound.SET_CAMERA,
                (packet, player, context) -> player.trackers().simulation().setCamera(packet, context));
        listeners.after(players, Play.Clientbound.PLAYER_POSITION, (packet, player, context) -> {
            player.trackers().position().playerPosition(packet, player.vehicle(), context);
            player.mitigations().cameraReturn().teleported(context.nanos());
            player.simulation()
                    .setback()
                    .current()
                    .teleportSent(player.teleports().sent(), context.nanos());
        });
        listeners.after(players, Play.Clientbound.PLAYER_ROTATION, (packet, player, context) -> {
            player.trackers().position().playerRotation(packet, context);
            player.trackers().rotation().playerRotation(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.PLAYER_LOOK_AT,
                (_, player, context) -> player.trackers().rotation().serverRotated(context));
        listeners.after(players, Play.Clientbound.SET_HEALTH, (packet, player, context) -> {
            player.trackers().food().setHealth(packet, context);
            player.trackers().health().setHealth(packet, context);
            player.trackers().vehicle().setHealth(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.PLAYER_ABILITIES,
                (packet, player, context) -> player.trackers().abilities().playerAbilities(packet, context));
        listeners.after(players, Play.Clientbound.UPDATE_MOB_EFFECT, (packet, player, context) -> {
            player.trackers().effects().updateMobEffect(packet, context);
            player.trackers().mount().updateMobEffect(packet, context);
        });
        listeners.after(players, Play.Clientbound.REMOVE_MOB_EFFECT, (packet, player, context) -> {
            player.trackers().effects().removeMobEffect(packet, context);
            player.trackers().mount().removeMobEffect(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.DAMAGE_EVENT,
                (packet, player, context) -> player.trackers().combat().damageEvent(packet, context));
        listeners.after(
                players,
                Play.Clientbound.EXPLODE,
                (packet, player, context) -> player.trackers().velocity().explode(packet, context));
        listeners.after(players, Play.Clientbound.GAME_EVENT, (packet, player, context) -> {
            player.trackers().gameMode().gameEvent(packet, context);
            player.trackers().health().gameEvent(packet, context);
            player.trackers().weather().gameEvent(packet, context);
            player.trackers().clientLoad().gameEvent(packet, context);
        });
        listeners.after(
                players,
                Play.Clientbound.MOVE_VEHICLE,
                (packet, player, context) -> player.trackers().vehicleUpdate().moveVehicle(packet, context));
    }
}
