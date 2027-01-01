/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.client;

import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.Set;

// where the viewer's client is, and empty from a teleport until the client accepts it
public final class ViewerPosition {

    private static final int FIRST_ID = -1; // ServerGamePacketListenerImpl.awaitingTeleport counts from 0

    private final ViewerClient client;
    private int nextId = FIRST_ID;
    private int pendingId;
    private boolean pending;
    private @Nullable Vector3d position;

    public ViewerPosition(ViewerClient client) {
        this.client = client;
    }

    public Optional<Vector3d> current() {
        return Optional.ofNullable(position);
    }

    public void accept(AcceptTeleportation packet) {
        if (pending && packet.id() == pendingId) {
            pending = false;
            position = packet.position();
        }
    }

    public void onPacket(ServerboundPacket packet) {
        if (pending) {
            return;
        }
        switch (packet) {
            case MovePlayerPosition move -> position = move.position();
            case MovePlayerPositionRotation move -> position = move.position();
            default -> {}
        }
    }

    public PlayerPosition teleport(EntityPosition to) {
        PlayerPosition teleport = client.packet(Play.Clientbound.PLAYER_POSITION);
        teleport.id(nextId());
        teleport.position(to.vector());
        teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
        teleport.rotation(to.rotation());
        teleport.relatives(Set.of());
        return teleport;
    }

    private int nextId() {
        pending = true;
        pendingId = nextId;
        position = null;
        nextId = nextId == Integer.MIN_VALUE ? FIRST_ID : nextId - 1;
        return pendingId;
    }
}
