/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class Cooldown extends ClientboundPacket {
    private static final NullableField<Identifier> COOLDOWN_GROUP = new NullableField<>(1);
    private static final IntField DURATION = new IntField(2);

    public Cooldown(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec duration = DURATION.asVarInt();
        codecs.from(Release.V1_21_4, COOLDOWN_GROUP.as(new IdentifierCodecByProtocol()), duration);
    }

    public @Nullable Identifier cooldownGroup() {
        return values.nullableAt(COOLDOWN_GROUP);
    }

    public void cooldownGroup(Identifier cooldownGroup) {
        values.set(COOLDOWN_GROUP, cooldownGroup);
    }

    public int duration() {
        return values.intAt(DURATION);
    }

    public void duration(int duration) {
        values.set(DURATION, duration);
    }
}
