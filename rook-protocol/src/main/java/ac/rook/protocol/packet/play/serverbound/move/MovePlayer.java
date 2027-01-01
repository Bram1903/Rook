/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.move;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.flag.FlagsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.packet.ServerboundPacket;

public abstract sealed class MovePlayer extends ServerboundPacket
        permits MovePlayerPosition, MovePlayerPositionRotation, MovePlayerRotation, MovePlayerStatusOnly {
    private static final BooleanField ON_GROUND = new BooleanField(0);
    private static final BooleanField HORIZONTAL_COLLISION = new BooleanField(1);
    private static final int ON_GROUND_BIT = 1;
    private static final int HORIZONTAL_COLLISION_BIT = 2;
    private static final UnsignedByteCodec FLAGS = new UnsignedByteCodec();

    private final int flagsAt;

    // every one of them ends with a byte of flags, behind fields of a fixed size
    MovePlayer(FieldValues values, int flagsAt) {
        super(values);
        this.flagsAt = flagsAt;
    }

    static FieldCodec flags() {
        return new FlagsFieldCodec(ON_GROUND, HORIZONTAL_COLLISION);
    }

    private boolean flag(BooleanField field, int bit) {
        return values.unchanged()
                ? (FLAGS.decode(values.sentBuffer(), values.within(values.start() + flagsAt, 1)) & bit) != 0
                : values.booleanAt(field);
    }

    public final boolean onGround() {
        return flag(ON_GROUND, ON_GROUND_BIT);
    }

    public final void onGround(boolean onGround) {
        values.set(ON_GROUND, onGround);
    }

    public final boolean horizontalCollision() {
        return flag(HORIZONTAL_COLLISION, HORIZONTAL_COLLISION_BIT);
    }

    public final void horizontalCollision(boolean horizontalCollision) {
        values.set(HORIZONTAL_COLLISION, horizontalCollision);
    }
}
