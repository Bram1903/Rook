/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.mode;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

public final class GameModeCodec implements Codec<GameMode> {
    private final Codec<GameMode> ids;

    public GameModeCodec(NumberCodec id) {
        this.ids = new ConstantCodec<>(id, OutOfBounds.ZERO, GameModeIds.BY_ID);
    }

    public GameModeCodec() {
        this(new VarIntCodec());
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return ids.skip(buffer, index, end);
    }

    @Override
    public GameMode decode(Buffer buffer, int index) {
        return ids.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, GameMode value) {
        return ids.encode(buffer, index, value);
    }

    @Override
    public @Nullable NumberedCodec<GameMode> numbered() {
        return ids.numbered();
    }
}
