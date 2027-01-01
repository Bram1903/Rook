/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.mode;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import org.jspecify.annotations.Nullable;

// vanilla sends -1 for a game mode that is not set, which an unsigned byte reads as an unknown id
public final class NotSetGameModeCodec implements NullableCodec<GameMode> {
    private static final int NOT_SET = -1;

    private final NumberCodec id;
    private final GameModeCodec gameMode;

    public NotSetGameModeCodec(NumberCodec id) {
        this.id = id;
        this.gameMode = new GameModeCodec(id);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return gameMode.skip(buffer, index, end);
    }

    @Override
    public @Nullable GameMode decode(Buffer buffer, int index) {
        return id.decode(buffer, index) == NOT_SET ? null : gameMode.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable GameMode value) {
        return value == null ? id.encode(buffer, index, NOT_SET) : gameMode.encode(buffer, index, value);
    }
}
