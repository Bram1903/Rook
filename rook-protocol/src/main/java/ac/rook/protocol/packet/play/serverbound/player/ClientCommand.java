/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.player;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class ClientCommand extends ServerboundPacket {
    private static final ObjectField<Action> ACTION = new ObjectField<>(0);

    public ClientCommand(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        Action respawn = Action.PERFORM_RESPAWN;
        Action stats = Action.REQUEST_STATS;
        codecs.from(Release.V1_21_4, action(List.of(respawn, stats)));
        codecs.from(Release.V26_1, action(List.of(respawn, stats, Action.REQUEST_GAMERULE_VALUES)));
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

    public static final class Action {
        public static final Action PERFORM_RESPAWN = new Action("perform_respawn");
        public static final Action REQUEST_STATS = new Action("request_stats");
        public static final Action REQUEST_GAMERULE_VALUES = new Action("request_gamerule_values");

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
