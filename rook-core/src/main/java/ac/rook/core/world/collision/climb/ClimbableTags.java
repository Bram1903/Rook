/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.climb;

import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.stream.Collectors;

@Getter
final class ClimbableTags {

    private Set<BlockType> climbable = Set.of();
    private Set<BlockType> trapdoors = Set.of();
    private Set<BlockType> glidedThrough = Set.of();
    private boolean knownByKind; // whether no block without BlockKind.CLIMBABLE is in the tags

    @Getter(AccessLevel.NONE)
    private @Nullable GameData readFrom;

    void update(PacketWorld world) {
        GameData data = world.data();
        if (data == readFrom) {
            return;
        }
        readFrom = data;
        Registry<BlockType> blocks = data.registry(Registries.BLOCK);
        climbable = blocks.tag(BlockTags.CLIMBABLE);
        trapdoors = blocks.entries().stream().filter(BlockKinds::isTrapdoor).collect(Collectors.toUnmodifiableSet());
        glidedThrough = blocks.tag(BlockTags.CAN_GLIDE_THROUGH);
        knownByKind = world.areAll(BlockKind.CLIMBABLE, climbable)
                && world.areAll(BlockKind.CLIMBABLE, Set.of(BlockType.SCAFFOLDING));
    }
}
