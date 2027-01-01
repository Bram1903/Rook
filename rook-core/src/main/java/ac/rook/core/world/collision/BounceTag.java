/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Set;

final class BounceTag {

    // BlockTags.SUPPRESSES_BOUNCE, which a server before 26.2 does not send
    private static final Set<BlockType> VANILLA = Set.of(BlockType.HONEY_BLOCK);

    private Set<BlockType> suppressing = VANILLA;

    @Getter(AccessLevel.PACKAGE)
    private boolean knownByKind = true; // whether no block without BlockKind.FACTOR is in the tag

    private @Nullable GameData readFrom;

    void update(PacketWorld world) {
        GameData data = world.data();
        if (data == readFrom) {
            return;
        }
        readFrom = data;
        Set<BlockType> tag = data.registry(Registries.BLOCK).tag(BlockTags.SUPPRESSES_BOUNCE);
        suppressing = tag.isEmpty() ? VANILLA : tag;
        knownByKind = world.areAll(BlockKind.FACTOR, suppressing);
    }

    boolean suppresses(BlockType type) {
        return suppressing.contains(type);
    }
}
