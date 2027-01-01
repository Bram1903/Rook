/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.tool;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.component.value.UnitCodec;

import java.util.List;

public final class UnbreakableCodecByProtocol implements CodecByProtocol<Unbreakable> {

    @Override
    public Codec<Unbreakable> on(ProtocolIds protocol) {
        if (protocol.protocol().isBefore(Release.V1_21_5)) {
            return new ConstantCodec<>(
                    new BooleanCodec(), OutOfBounds.REJECT, List.of(Unbreakable.HIDDEN, Unbreakable.SHOWN));
        }
        return new UnitCodec<>(Unbreakable.SHOWN);
    }
}
