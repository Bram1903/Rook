/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.mode;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;

// a game mode is sent one higher, so that 0 says there is none
public final class OptionalGameModeCodec implements NullableCodec<GameMode> {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int ABSENT = 0;
    private static final List<GameMode> GAME_MODES =
            List.of(GameMode.SURVIVAL, GameMode.CREATIVE, GameMode.ADVENTURE, GameMode.SPECTATOR);

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return VAR_INT.skip(buffer, index, end);
    }

    @Override
    public @Nullable GameMode decode(Buffer buffer, int index) {
        long sent = VAR_INT.decode(buffer, index);
        if (sent == ABSENT) {
            return null;
        }
        long id = sent - 1;
        return id >= 0 && id < GAME_MODES.size() ? GAME_MODES.get((int) id) : GameMode.SURVIVAL;
    }

    @Override
    public int encode(Buffer buffer, int index, @Nullable GameMode value) {
        if (value == null) {
            return VAR_INT.encode(buffer, index, ABSENT);
        }
        int id = GAME_MODES.indexOf(value);
        if (id < 0) {
            throw new IllegalArgumentException("No id for " + value + " in this release");
        }
        return VAR_INT.encode(buffer, index, id + 1L);
    }
}
