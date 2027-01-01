/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.firework;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class FireworksCodec implements Codec<Fireworks> {
    private static final NumberCodec FLIGHT = new VarIntCodec();
    private static final int MAX_EXPLOSIONS = 256;

    private final ListCodec<FireworkExplosion> explosions =
            new ListCodec<>(new FireworkExplosionCodec(), MAX_EXPLOSIONS);

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = FLIGHT.skip(buffer, index, end);
        return at < 0 ? -1 : explosions.skip(buffer, at, end);
    }

    @Override
    public Fireworks decode(Buffer buffer, int index) {
        int at = FLIGHT.skip(buffer, index, buffer.length());
        return new Fireworks((int) FLIGHT.decode(buffer, index), explosions.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, Fireworks value) {
        int at = FLIGHT.encode(buffer, index, value.flightDuration());
        return explosions.encode(buffer, at, value.explosions());
    }
}
