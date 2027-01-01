/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.team;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam.Parameters;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class TeamParametersCodec implements Codec<Parameters> {
    private static final Parameters NOTHING_READ = Parameters.of(Text.literal(""));

    private final List<ParametersPart<?>> parts;
    private final int collisionRule;

    TeamParametersCodec(List<ParametersPart<?>> parts, ParametersPart<?> collisionRule) {
        this.parts = List.copyOf(parts);
        this.collisionRule = parts.indexOf(collisionRule);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        for (int part = 0; part < parts.size() && at >= 0; part++) {
            at = parts.get(part).skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public Parameters decode(Buffer buffer, int index) {
        Parameters read = NOTHING_READ;
        int at = index;
        for (ParametersPart<?> part : parts) {
            read = part.decode(buffer, at, read);
            at = part.skip(buffer, at, buffer.length());
        }
        return read;
    }

    // past the texts before it without decoding them
    public @Nullable CollisionRule collisionRule(Buffer buffer, int index) {
        int at = index;
        for (int part = 0; part < collisionRule; part++) {
            at = parts.get(part).skip(buffer, at, buffer.length());
        }
        return parts.get(collisionRule).decode(buffer, at, NOTHING_READ).collisionRule();
    }

    @Override
    public int encode(Buffer buffer, int index, Parameters value) {
        int at = index;
        for (ParametersPart<?> part : parts) {
            at = part.encode(buffer, at, value);
        }
        return at;
    }
}
