/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.data;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.level.GlobalPosition;

public final class LodestoneTrackerCodec implements Codec<LodestoneTracker> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final NullableCodec<GlobalPosition> target;

    public LodestoneTrackerCodec(Codec<Dimension> dimension, Codec<BlockPosition> position) {
        this.target = new OptionalValueCodec<>(new CompositeCodec<>(
                dimension, GlobalPosition::dimension, position, GlobalPosition::position, GlobalPosition::new));
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = target.skip(buffer, index, end);
        return at < 0 ? -1 : FLAG.skip(buffer, at, end);
    }

    @Override
    public LodestoneTracker decode(Buffer buffer, int index) {
        int trackedAt = target.skip(buffer, index, buffer.length());
        return new LodestoneTracker(target.decode(buffer, index), FLAG.decode(buffer, trackedAt) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, LodestoneTracker value) {
        return FLAG.encode(buffer, target.encode(buffer, index, value.target()), value.tracked() ? 1 : 0);
    }
}
