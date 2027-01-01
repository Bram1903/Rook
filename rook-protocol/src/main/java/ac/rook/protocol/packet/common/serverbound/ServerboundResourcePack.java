/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.serverbound;

import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ServerboundResourcePack extends ServerboundPacket {
    private static final NullableField<UUID> ID = new NullableField<>(1);
    private static final ObjectField<Action> ACTION = new ObjectField<>(2);

    public ServerboundResourcePack(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec actions = action(List.of(
                Action.SUCCESSFULLY_LOADED,
                Action.DECLINED,
                Action.FAILED_DOWNLOAD,
                Action.ACCEPTED,
                Action.DOWNLOADED,
                Action.INVALID_URL,
                Action.FAILED_RELOAD,
                Action.DISCARDED));

        codecs.from(Release.V1_21_4, ID.as(new UuidCodec()), actions);
    }

    private static FieldCodec action(List<Action> actions) {
        return ACTION.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, actions));
    }

    public enum Action {
        SUCCESSFULLY_LOADED,
        DECLINED,
        FAILED_DOWNLOAD,
        ACCEPTED,
        DOWNLOADED,
        INVALID_URL,
        FAILED_RELOAD,
        DISCARDED;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
