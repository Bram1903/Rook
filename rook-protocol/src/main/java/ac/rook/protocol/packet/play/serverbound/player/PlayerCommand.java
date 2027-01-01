/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.player;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class PlayerCommand extends ServerboundPacket {
    private static final IntField ENTITY_ID = new IntField(0);
    private static final ObjectField<Action> ACTION = new ObjectField<>(1);
    private static final IntField DATA = new IntField(2);

    public PlayerCommand(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        Action press = Action.PRESS_SHIFT_KEY;
        Action release = Action.RELEASE_SHIFT_KEY;
        Action stopSleeping = Action.STOP_SLEEPING;
        Action startSprinting = Action.START_SPRINTING;
        Action stopSprinting = Action.STOP_SPRINTING;
        Action startJump = Action.START_RIDING_JUMP;
        Action stopJump = Action.STOP_RIDING_JUMP;
        Action openInventory = Action.OPEN_INVENTORY;
        Action fallFlying = Action.START_FALL_FLYING;
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec data = DATA.asVarInt();
        codecs.from(
                Release.V1_21_4,
                entityId,
                action(List.of(
                        press,
                        release,
                        stopSleeping,
                        startSprinting,
                        stopSprinting,
                        startJump,
                        stopJump,
                        openInventory,
                        fallFlying)),
                data);
        codecs.from(
                Release.V1_21_6,
                entityId,
                action(List.of(
                        stopSleeping, startSprinting, stopSprinting, startJump, stopJump, openInventory, fallFlying)),
                data);
    }

    private static FieldCodec action(List<Action> actions) {
        return ACTION.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, actions));
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    public Action action() {
        return values.objectAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    public int data() {
        return values.intAt(DATA);
    }

    public void data(int data) {
        values.set(DATA, data);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }

    public static final class Action {
        public static final Action PRESS_SHIFT_KEY = new Action("press_shift_key");
        public static final Action RELEASE_SHIFT_KEY = new Action("release_shift_key");
        public static final Action STOP_SLEEPING = new Action("stop_sleeping");
        public static final Action START_SPRINTING = new Action("start_sprinting");
        public static final Action STOP_SPRINTING = new Action("stop_sprinting");
        public static final Action START_RIDING_JUMP = new Action("start_riding_jump");
        public static final Action STOP_RIDING_JUMP = new Action("stop_riding_jump");
        public static final Action OPEN_INVENTORY = new Action("open_inventory");
        public static final Action START_FALL_FLYING = new Action("start_fall_flying");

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
