/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.firework.FireworkExplosionCodec;
import ac.rook.protocol.world.item.component.value.firework.FireworksCodec;

import java.util.List;

public final class FireworkComponents implements ComponentGroup {

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(DataComponentType.FIREWORK_EXPLOSION, new FireworkExplosionCodec(), null),
                new ComponentCodec<>(DataComponentType.FIREWORKS, new FireworksCodec(), null));
    }
}
