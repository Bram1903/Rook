/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.use;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.Identifier;

public final class UseCooldownCodec implements Codec<UseCooldown> {
    private static final Codec<Float> SECONDS = BoxedCodec.ofFloat(new FloatCodec());

    private final OptionalValueCodec<Identifier> group;

    public UseCooldownCodec(Codec<Identifier> identifier) {
        this.group = new OptionalValueCodec<>(identifier);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = SECONDS.skip(buffer, index, end);
        return at < 0 ? -1 : group.skip(buffer, at, end);
    }

    @Override
    public UseCooldown decode(Buffer buffer, int index) {
        return new UseCooldown(SECONDS.decode(buffer, index), group.decode(buffer, index + Float.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, UseCooldown value) {
        int at = SECONDS.encode(buffer, index, value.seconds());
        return group.encode(buffer, at, value.cooldownGroup());
    }
}
