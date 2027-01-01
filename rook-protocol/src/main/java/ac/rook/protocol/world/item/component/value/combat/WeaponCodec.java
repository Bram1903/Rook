/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class WeaponCodec implements Codec<Weapon> {
    private static final NumberCodec DAMAGE = new VarIntCodec();
    private static final Codec<Float> SECONDS = BoxedCodec.ofFloat(new FloatCodec());

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = DAMAGE.skip(buffer, index, end);
        return at < 0 ? -1 : SECONDS.skip(buffer, at, end);
    }

    @Override
    public Weapon decode(Buffer buffer, int index) {
        int at = DAMAGE.skip(buffer, index, buffer.length());
        return new Weapon((int) DAMAGE.decode(buffer, index), SECONDS.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, Weapon value) {
        int at = DAMAGE.encode(buffer, index, value.itemDamagePerAttack());
        return SECONDS.encode(buffer, at, value.disableBlockingForSeconds());
    }
}
