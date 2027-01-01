/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.content;

import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.profile.ResolvableProfileCodec;

import java.util.List;

public final class ProfileComponents implements ComponentGroup {
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(new ComponentCodec<>(
                DataComponentType.PROFILE,
                protocol -> new ResolvableProfileCodec(
                        protocol.protocol().isAtLeast(Release.V1_21_9) ? identifier.on(protocol) : null),
                null));
    }
}
