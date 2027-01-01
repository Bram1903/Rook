/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.team;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam.Parameters;

import java.util.function.BiFunction;
import java.util.function.Function;

record ParametersPart<T>(Codec<T> codec, Function<Parameters, T> part, BiFunction<Parameters, T, Parameters> with) {

    int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    Parameters decode(Buffer buffer, int index, Parameters into) {
        return with.apply(into, codec.decode(buffer, index));
    }

    int encode(Buffer buffer, int index, Parameters parameters) {
        return codec.encode(buffer, index, part.apply(parameters));
    }
}
