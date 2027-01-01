/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.dimension;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.Registries;

import java.util.List;

public final class DimensionTypeNumberCodecByProtocol implements CodecByProtocol<DimensionType> {
    private static final int FIRST_NUMBER = -1;

    private final NumberCodec number;

    public DimensionTypeNumberCodecByProtocol(NumberCodec number) {
        this.number = number;
    }

    // a number is one less than the id in the registry
    @Override
    public Codec<DimensionType> on(ProtocolIds protocol) {
        List<DimensionType> types =
                protocol.registries().registry(Registries.DIMENSION_TYPE).entries();
        return new ConstantCodec<>(number, FIRST_NUMBER, OutOfBounds.REJECT, types);
    }
}
