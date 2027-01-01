/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;
import ac.rook.protocol.world.item.stack.ComponentStack;
import ac.rook.protocol.world.item.stack.PatchEntries;
import org.jspecify.annotations.Nullable;

public final class ProtocolStacks {
    private static final int NO_ITEM = -1;

    private final ComponentCodecs codecs;
    private final ProtocolIds ids;
    private final Registry<ItemType> items;
    private volatile @Nullable ProtocolComponents components;

    public ProtocolStacks(ComponentCodecs codecs, ProtocolIds ids) {
        this.codecs = codecs;
        this.ids = ids;
        this.items = ids.registries().registry(Registries.ITEM);
    }

    public @Nullable ItemStack stack(ItemType type, int count) {
        int id = items.idOf(type);
        if (id < 0 && !type.equals(ItemType.AIR)) {
            return null;
        }
        Protocol protocol = ids.protocol();
        ProtocolComponents of = components();
        if (type.equals(ItemType.AIR) || count <= 0) {
            return new ComponentStack(of, ItemType.AIR, NO_ITEM, 0, PatchEntries.EMPTY);
        }
        return new ComponentStack(of, type, id, count, PatchEntries.EMPTY);
    }

    private ProtocolComponents components() {
        ProtocolComponents built = components;
        if (built == null) {
            built = new ProtocolComponents(codecs, ids);
            components = built;
        }
        return built;
    }
}
