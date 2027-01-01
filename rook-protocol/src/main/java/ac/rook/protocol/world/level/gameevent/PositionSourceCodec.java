/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.gameevent;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.geometry.position.BlockPositionCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public final class PositionSourceCodec implements Codec<PositionSource> {
    private static final Identifier BLOCK = Identifier.withDefaultNamespace("block");
    private static final Identifier ENTITY = Identifier.withDefaultNamespace("entity");
    private static final NumberCodec ENTITY_ID = new VarIntCodec();
    private static final NumberCodec Y_OFFSET = new FloatCodec();

    // the order vanilla registers them in
    private static final Codec<Identifier> TYPE =
            new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, List.of(BLOCK, ENTITY));
    private static final Codec<BlockPosition> POSITION = new BlockPositionCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TYPE.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        Identifier sent = TYPE.decode(buffer, index);
        if (sent.equals(BLOCK)) {
            return POSITION.skip(buffer, at, end);
        }
        if (!sent.equals(ENTITY)) {
            return -1;
        }
        int offset = ENTITY_ID.skip(buffer, at, end);
        return offset >= 0 ? Y_OFFSET.skip(buffer, offset, end) : offset;
    }

    @Override
    public PositionSource decode(Buffer buffer, int index) {
        int at = TYPE.skip(buffer, index, buffer.length());
        if (TYPE.decode(buffer, index).equals(BLOCK)) {
            return new BlockPositionSource(POSITION.decode(buffer, at));
        }
        int offset = ENTITY_ID.skip(buffer, at, buffer.length());
        return new EntityPositionSource(
                (int) ENTITY_ID.decode(buffer, at), Float.intBitsToFloat((int) Y_OFFSET.decode(buffer, offset)));
    }

    @Override
    public int encode(Buffer buffer, int index, PositionSource value) {
        return switch (value) {
            case BlockPositionSource block ->
                POSITION.encode(buffer, TYPE.encode(buffer, index, BLOCK), block.position());
            case EntityPositionSource entity -> {
                int at = ENTITY_ID.encode(buffer, TYPE.encode(buffer, index, ENTITY), entity.entityId());
                yield Y_OFFSET.encode(buffer, at, Float.floatToRawIntBits(entity.yOffset()));
            }
            default -> throw new IllegalArgumentException("Unknown position source " + value);
        };
    }
}
