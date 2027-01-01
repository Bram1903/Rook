/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.block;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.direction.DirectionCodecs;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class PlayerAction extends ServerboundPacket {
    private static final ObjectField<Action> ACTION = new ObjectField<>(0);
    private static final ObjectField<BlockPosition> POSITION = new ObjectField<>(1);
    private static final ObjectField<Direction> DIRECTION = new ObjectField<>(2);
    private static final IntField SEQUENCE = new IntField(3);

    public PlayerAction(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        Action start = Action.START_DESTROY_BLOCK;
        Action abort = Action.ABORT_DESTROY_BLOCK;
        Action stop = Action.STOP_DESTROY_BLOCK;
        Action dropAll = Action.DROP_ALL_ITEMS;
        Action drop = Action.DROP_ITEM;
        Action release = Action.RELEASE_USE_ITEM;
        Action swap = Action.SWAP_ITEM_WITH_OFFHAND;
        Action stab = Action.STAB;
        FieldCodecByProtocol position = POSITION.as(new BlockPositionCodec());
        FieldCodec direction = DIRECTION.as(new DirectionCodecs().unsignedByteRemainder());
        FieldCodec sequence = SEQUENCE.asVarInt();
        FieldCodec withSwap = action(List.of(start, abort, stop, dropAll, drop, release, swap));
        codecs.from(Release.V1_21_4, withSwap, position, direction, sequence);
        codecs.from(
                Release.V1_21_11,
                action(List.of(start, abort, stop, dropAll, drop, release, swap, stab)),
                position,
                direction,
                sequence);
        codecs.from(
                Release.V26_3,
                action(List.of(
                        start, Action.CHANGE_DESTROY_DIRECTION, abort, stop, dropAll, drop, release, swap, stab)),
                position,
                direction,
                sequence);
        codecs.from(
                Release.V26_4,
                action(List.of(
                        start,
                        Action.CHANGE_DESTROY_DIRECTION,
                        abort,
                        stop,
                        dropAll,
                        drop,
                        release,
                        Action.CANCEL_USE_ITEM,
                        swap,
                        stab)),
                position,
                direction,
                sequence);
    }

    public BlockPosition position() {
        return values.objectAt(POSITION);
    }

    private static FieldCodec action(List<Action> actions) {
        return ACTION.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, actions));
    }

    public Action action() {
        return values.objectAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    public void position(BlockPosition position) {
        values.set(POSITION, position);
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

    public Direction direction() {
        return values.objectAt(DIRECTION);
    }

    public void direction(Direction direction) {
        values.set(DIRECTION, direction);
    }

    public int directionId() {
        return values.sentNumberAt(DIRECTION);
    }

    public void directionId(int directionId) {
        values.setSentNumber(DIRECTION, directionId);
    }

    public int sequence() {
        return values.intAt(SEQUENCE);
    }

    public void sequence(int sequence) {
        values.set(SEQUENCE, sequence);
    }

    public static final class Action {
        public static final Action START_DESTROY_BLOCK = new Action("start_destroy_block");
        public static final Action CHANGE_DESTROY_DIRECTION = new Action("change_destroy_direction");
        public static final Action ABORT_DESTROY_BLOCK = new Action("abort_destroy_block");
        public static final Action STOP_DESTROY_BLOCK = new Action("stop_destroy_block");
        public static final Action DROP_ALL_ITEMS = new Action("drop_all_items");
        public static final Action DROP_ITEM = new Action("drop_item");
        public static final Action RELEASE_USE_ITEM = new Action("release_use_item");
        public static final Action CANCEL_USE_ITEM = new Action("cancel_use_item");
        public static final Action SWAP_ITEM_WITH_OFFHAND = new Action("swap_item_with_offhand");
        public static final Action STAB = new Action("stab");

        private final String name;

        private Action(String name) {
            this.name = name;
        }

        public String name() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
