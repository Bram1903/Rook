/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud.scoreboard;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class ResetScore extends ClientboundPacket {
    private static final ObjectField<String> OWNER = new ObjectField<>(0);
    private static final NullableField<String> OBJECTIVE_NAME = new NullableField<>(1);

    public ResetScore(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, OWNER.as(new StringCodec()), OBJECTIVE_NAME.asOptional(new StringCodec()));
    }

    public String owner() {
        return values.objectAt(OWNER);
    }

    public void owner(String owner) {
        values.set(OWNER, owner);
    }

    public @Nullable String objectiveName() {
        return values.nullableAt(OBJECTIVE_NAME);
    }

    public void objectiveName(String objectiveName) {
        values.set(OBJECTIVE_NAME, objectiveName);
    }
}
