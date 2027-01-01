/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.block;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.direction.DirectionCodecs;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3fCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.hand.InteractionHandCodecs;
import org.jspecify.annotations.Nullable;

public final class UseItemOn extends ServerboundPacket {
    private static final NullableField<InteractionHand> HAND = new NullableField<>(0);
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(1);
    private static final NullableField<Direction> DIRECTION = new NullableField<>(2);
    private static final ObjectField<Vector3f> CURSOR_POSITION = new ObjectField<>(3);
    private static final BooleanField INSIDE = new BooleanField(4);
    private static final BooleanField WORLD_BORDER_HIT = new BooleanField(5);
    private static final IntField SEQUENCE = new IntField(6);

    public UseItemOn(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        InteractionHandCodecs hands = new InteractionHandCodecs();
        DirectionCodecs directions = new DirectionCodecs();
        FieldCodec hand = HAND.as(hands.rejectingUnknown());
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        FieldCodec direction = DIRECTION.as(directions.rejectingUnknown());
        FieldCodec floats = CURSOR_POSITION.as(new Vector3fCodec());
        FieldCodec inside = INSIDE.asBoolean();
        FieldCodec worldBorderHit = WORLD_BORDER_HIT.asBoolean();
        FieldCodec sequence = SEQUENCE.asVarInt();
        codecs.from(Release.V1_21_4, hand, position, direction, floats, inside, worldBorderHit, sequence);
        codecs.from(
                Release.V26_3,
                HAND.as(hands.mainHandForUnknown()),
                position,
                DIRECTION.as(directions.wrapping()),
                floats,
                inside,
                worldBorderHit,
                sequence);
    }

    @Override
    public boolean finite() {
        return values.objectAt(CURSOR_POSITION).finite();
    }

    public InteractionHand hand() {
        InteractionHand hand = values.nullableAt(HAND);
        return hand != null ? hand : InteractionHand.MAIN_HAND;
    }

    public void hand(InteractionHand hand) {
        values.set(HAND, hand);
    }

    public int handId() {
        return values.sentNumberAt(HAND);
    }

    public int directionId() {
        return values.sentNumberAt(DIRECTION);
    }

    public @Nullable BlockHitResult hitResult() {
        Direction direction = values.nullableAt(DIRECTION);
        if (direction == null) {
            return null;
        }
        return BlockHitResult.of(values.objectAt(POSITION), direction, values.objectAt(CURSOR_POSITION))
                .withInside(values.booleanAt(INSIDE))
                .withWorldBorderHit(values.booleanAt(WORLD_BORDER_HIT));
    }

    public void hitResult(BlockHitResult hitResult) {
        values.set(POSITION, hitResult.position());
        values.set(DIRECTION, hitResult.direction());
        values.set(CURSOR_POSITION, hitResult.cursorPosition());
        values.set(INSIDE, hitResult.inside());
        values.set(WORLD_BORDER_HIT, hitResult.worldBorderHit());
    }

    public int x() {
        return values.blockCoordinateAt(POSITION, Axis.X);
    }

    public int y() {
        return values.blockCoordinateAt(POSITION, Axis.Y);
    }

    public int z() {
        return values.blockCoordinateAt(POSITION, Axis.Z);
    }

    public @Nullable Direction direction() {
        return values.nullableAt(DIRECTION);
    }

    public int sequence() {
        return values.intAt(SEQUENCE);
    }

    public void sequence(int sequence) {
        values.set(SEQUENCE, sequence);
    }
}
