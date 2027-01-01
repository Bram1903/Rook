/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.entity.move;

import ac.rook.core.replay.recording.entry.PacketPlace;
import lombok.Getter;

import java.util.Objects;
import java.util.function.UnaryOperator;

// a client that steers an entity moves its position, and the server's packets then only the sent one
public final class EntityMovement {

    @Getter
    private EntityPosition position;

    // Entity.getPositionCodec
    @Getter
    private EntityPosition sentPosition;

    @Getter
    private boolean steered;

    private PacketPlace movedBy;

    public EntityMovement(EntityPosition added, PacketPlace addedBy) {
        this.position = added;
        this.sentPosition = added;
        this.movedBy = addedBy;
    }

    public boolean movedSince(PacketPlace packet) {
        return movedBy.compareTo(packet) > 0;
    }

    public void move(PacketPlace by, UnaryOperator<EntityPosition> move) {
        send(move);
        if (!steered) {
            movedBy = by;
        }
    }

    public void rotate(UnaryOperator<EntityPosition> rotate) {
        send(rotate);
    }

    public void steer(PacketPlace by, UnaryOperator<EntityPosition> move) {
        steered = true;
        position = move.apply(position);
        movedBy = by;
    }

    public void release() {
        steered = false;
        position = sentPosition;
    }

    public EntityMovement copy() {
        EntityMovement copy = new EntityMovement(position, movedBy);
        copy.sentPosition = sentPosition;
        copy.steered = steered;
        return copy;
    }

    private void send(UnaryOperator<EntityPosition> change) {
        sentPosition = change.apply(sentPosition);
        if (!steered) {
            position = sentPosition;
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EntityMovement movement
                && movement.position.equals(position)
                && movement.sentPosition.equals(sentPosition)
                && movement.steered == steered
                && movement.movedBy.equals(movedBy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, sentPosition, steered, movedBy);
    }
}
