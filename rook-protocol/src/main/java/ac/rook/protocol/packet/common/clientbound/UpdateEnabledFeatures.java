/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.clientbound;

import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.IdentifierCheck;
import ac.rook.protocol.codec.string.IdentifierCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class UpdateEnabledFeatures extends ClientboundPacket {
    private static final ObjectField<List<Identifier>> FEATURES = new ObjectField<>(0);

    public UpdateEnabledFeatures(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, FEATURES.as(new ListCodec<>(new IdentifierCodec(IdentifierCheck.V1_21_4))));
    }

    public List<Identifier> features() {
        return values.objectAt(FEATURES);
    }

    public void features(List<Identifier> features) {
        values.set(FEATURES, List.copyOf(features));
    }
}
