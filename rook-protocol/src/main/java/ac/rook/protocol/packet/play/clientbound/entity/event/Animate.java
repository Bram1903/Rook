/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.event;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.packet.play.id.AnimateActionIds;
import ac.rook.protocol.packet.play.id.ConstantIds;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class Animate extends EntityPacket {
    private static final NullableField<Action> ACTION = new NullableField<>(1);

    public Animate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        ConstantIds<Action> actions = new AnimateActionIds().ids();
        for (Release release : actions.changes()) {
            codecs.from(
                    release, ENTITY_ID.asVarInt(), ACTION.asNullable(actions.codec(new UnsignedByteCodec(), release)));
        }
    }

    public @Nullable Action action() {
        return values.nullableAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    public static final class Action {
        public static final Action SWING_MAIN_HAND = new Action("swing_main_hand");
        public static final Action WAKE_UP = new Action("wake_up");
        public static final Action SWING_OFF_HAND = new Action("swing_off_hand");
        public static final Action CRITICAL_HIT = new Action("critical_hit");
        public static final Action MAGIC_CRITICAL_HIT = new Action("magic_critical_hit");

        private final String name;

        private Action(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
