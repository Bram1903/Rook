/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.world.level.chunk.section.SectionFormats;

public final class SectionBlobFieldCodecByProtocol implements FieldCodecByProtocol {
    private final int field;

    public SectionBlobFieldCodecByProtocol(NullableField<Object> field) {
        this.field = field.index();
    }

    @Override
    public FieldCodec on(ProtocolIds protocol) {
        return new SectionBlobFieldCodec(field, new SectionFormats().of(protocol));
    }
}
