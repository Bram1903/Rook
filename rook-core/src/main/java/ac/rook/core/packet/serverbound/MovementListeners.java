/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.packet.play.serverbound.vehicle.ServerboundMoveVehicle;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.List;

public final class MovementListeners implements ProtocolListeners {

    private final Attachment<RookPlayer> players;

    public MovementListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(players, Play.Serverbound.MOVE_PLAYER_POS, (packet, player, context) -> {
            player.trackers().position().movePlayerPosition(packet);
            confirmOnFoot(player);
            checkMove(player, packet, context);
            player.checks().position(packet.x(), packet.y(), packet.z(), context.nanos());
            player.packetCancels().startHold(context.serial());
            cancelOrWait(player, packet, context);
        });
        listeners.listen(players, Play.Serverbound.MOVE_PLAYER_POS_ROT, (packet, player, context) -> {
            player.trackers().position().movePlayerPositionRotation(packet);
            player.trackers().rotation().moved(packet.rotation());
            confirmOnFoot(player);
            checkMove(player, packet, context);
            player.checks().position(packet.x(), packet.y(), packet.z(), context.nanos());
            player.checks().rotation(packet.rotation(), context.nanos());
            if (player.teleports().acknowledging() != null) {
                player.packetCancels().clearGround(context);
                player.packetCancels().acceptPosition(packet, context);
            } else {
                player.packetCancels().startHold(context.serial());
                cancelOrWait(player, packet, context);
            }
        });
        listeners.listen(players, Play.Serverbound.MOVE_PLAYER_ROT, (packet, player, context) -> {
            player.trackers()
                    .position()
                    .movePlayerRotation(packet, player.vehicle().riding());
            player.trackers().rotation().movedByRotation(packet.rotation());
            player.vehicle().moves().responses().playerRotated();
            checkMove(player, packet, context);
            player.checks().rotation(packet.rotation(), context.nanos());
            cancelOrWait(player, packet, context);
        });
        listeners.listen(players, Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, (packet, player, context) -> {
            player.trackers().position().movePlayerStatusOnly(packet);
            checkMove(player, packet, context);
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
            cancelOrWait(player, packet, context);
        });
        listeners.listen(players, Play.Serverbound.ACCEPT_TELEPORTATION, MovementListeners::acceptTeleportation);
        listeners.listen(players, Play.Serverbound.MOVE_VEHICLE, (packet, player, context) -> {
            boolean steers = !player.steering().cannotSteer();
            if (steers) {
                player.trackers().vehicleMove().moveVehicle(packet);
                player.trackers().simulation().moveVehicle();
            }
            player.checks().packet(packet, context.nanos());
            player.packetCancels().clearGround(context);
            player.packetCancels().startHold(context.serial());
            if (cancelledVehicleMove(player, packet, context) && steers) {
                player.trackers().vehicleMove().removeLast();
            }
        });
        listeners.listen(players, Play.Serverbound.PADDLE_BOAT, (packet, player, context) -> {
            player.trackers().vehicleMove().paddleBoat(packet, player.ticks().count() + 1);
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        listeners.listen(players, Play.Serverbound.PLAYER_INPUT, (packet, player, context) -> {
            player.trackers().input().playerInput(packet);
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        listeners.listen(players, Play.Serverbound.PLAYER_COMMAND, (packet, player, context) -> {
            if (packet.entityId() == player.user().entityId()) {
                playerCommand(packet, player);
            }
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
        });
        for (PacketType<? extends ServerboundPacket> type : List.of(
                Play.Serverbound.TELEPORT_TO_ENTITY,
                Play.Serverbound.SPECTATE_ENTITY,
                Play.Serverbound.SPECTATOR_ACTION)) {
            listeners.listen(players, type, (packet, player, context) -> {
                player.checks().packet(packet, context.nanos());
                player.packetCancels().cancelIfMitigated(MitigationType.MOVE, packet, context);
            });
        }
        listeners.listen(players, Play.Serverbound.PLAYER_ABILITIES, (packet, player, context) -> {
            player.trackers().abilities().onUpdateAbilities(packet);
            player.checks().packet(packet, context.nanos());
            player.packetCancels().cancelIfMitigated(MitigationType.PACKET, packet, context);
            player.packetCancels().cancelIfMitigated(MitigationType.MOVE, packet, context);
        });
    }

    private static void playerCommand(PlayerCommand packet, RookPlayer player) {
        player.trackers()
                .attribute()
                .playerCommand(packet, player.flags().sprinting().is(true));
        player.trackers().flags().playerCommand(packet);
        player.trackers().vehicleMove().playerCommand(packet, player.ticks().count() + 1);
        if (PlayerCommand.Action.START_RIDING_JUMP.equals(packet.action())) {
            player.vehicle().ridingJump(player.ticks().count() + 1);
            player.trackers().mount().ridingJump();
        }
    }

    private static void acceptTeleportation(AcceptTeleportation packet, RookPlayer player, ListenContext context) {
        player.trackers()
                .position()
                .acceptTeleportation(packet, player.simulation().setback().newest());
        player.vehicle().confirmByClient(player.teleports().rideBefore());
        player.trackers().rotation().accepted();
        player.trackers().dig().teleportAccepted();
        player.connectionLimits().responseOrder().accepted(packet, context.nanos());
        player.checks().packet(packet, context.nanos());
        Vector3d position = packet.position();
        Rotation rotation = packet.rotation();
        if (position != null && rotation != null) {
            player.checks().position(position.x(), position.y(), position.z(), context.nanos());
            player.checks().rotation(rotation, context.nanos());
            player.packetCancels().acceptPosition(packet, context);
        }
    }

    private static void confirmOnFoot(RookPlayer player) {
        if (player.positions().moveFromTick().isTrue()) {
            player.vehicle().confirmByClient(true);
        }
    }

    private static void checkMove(RookPlayer player, ServerboundPacket packet, ListenContext context) {
        player.trackers().simulation().move();
        player.checks().packet(packet, context.nanos());
    }

    private static boolean cancelledVehicleMove(
            RookPlayer player, ServerboundMoveVehicle packet, ListenContext context) {
        if (player.mitigations().setbacks().cancelsVehicleMove(context.nanos())) {
            player.packetCancels().cancel(MitigationType.MOVE, packet, CancelReason.SETBACK, context);
            return true;
        }
        return player.packetCancels().cancelOrWait(MitigationType.MOVE, packet, context);
    }

    private static void cancelOrWait(RookPlayer player, ServerboundPacket packet, ListenContext context) {
        player.packetCancels().clearGround(context);
        player.packetCancels().cancelOrWait(MitigationType.MOVE, packet, context);
    }
}
