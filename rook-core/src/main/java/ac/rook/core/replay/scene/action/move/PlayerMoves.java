/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.move;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.type.PacketType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class PlayerMoves implements ScenePart {

    private static final Set<PacketType<?>> MOVES = Set.of(
            Play.Serverbound.MOVE_PLAYER_POS,
            Play.Serverbound.MOVE_PLAYER_POS_ROT,
            Play.Serverbound.MOVE_PLAYER_ROT,
            Play.Serverbound.MOVE_PLAYER_STATUS_ONLY);

    private final SceneContext context;
    private final RecordedWorld world;
    private final List<Consumer<PlayerMove>> listeners;
    private @Nullable EntityPosition position;

    public PlayerMoves(SceneContext context, RecordedWorld world, List<Consumer<PlayerMove>> listeners) {
        this.context = context;
        this.world = world;
        this.listeners = List.copyOf(listeners);
        this.position = world.playerPosition().orElse(null);
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (packet.type().equals(Play.Serverbound.ACCEPT_TELEPORTATION)
                && context.decode(packet, world) instanceof AcceptTeleportation accepted) {
            teleported(accepted.position());
        } else if (MOVES.contains(packet.type()) && context.decode(packet, world) instanceof MovePlayer moved) {
            world.playerPosition().ifPresent(to -> move(to, moved.onGround()));
        }
    }

    // before 26.3 the client sends where the teleport put it as a move right behind it
    private void teleported(@Nullable Vector3d to) {
        position = to != null
                ? world.playerPosition()
                        .map(at -> at.at(to.x(), to.y(), to.z()))
                        .orElse(null)
                : null;
    }

    private void move(EntityPosition to, boolean onGround) {
        if (position != null) {
            PlayerMove move = new PlayerMove(position, to, onGround);
            listeners.forEach(listener -> listener.accept(move));
        }
        position = to;
    }
}
