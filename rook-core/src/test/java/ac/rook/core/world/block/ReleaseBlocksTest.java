/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// players hold the same sections where these are equal, and each other one makes the kinds of every block again
class ReleaseBlocksTest {

    private static final Identifier BIOMES = Identifier.parse("worldgen/biome");
    private static final Identifier BLOCKS = Identifier.parse("block");

    private final Protocols protocols = Protocols.load(getClass().getClassLoader());
    private final GameData shipped = HeadlessProtocol.data(Release.V26_4);

    @Test
    void areTheSameWithOtherBiomes() {
        GameData forest = synced(List.of(biome("forest")), List.of());
        GameData desert = synced(List.of(biome("desert")), List.of());

        assertThat(ReleaseBlocks.of(forest)).isEqualTo(ReleaseBlocks.of(desert)).isEqualTo(ReleaseBlocks.of(shipped));
    }

    @Test
    void differWhereTheServerTagsOthersClimbable() {
        GameData stone = synced(List.of(), List.of(climbable(1)));

        assertThat(ReleaseBlocks.of(stone)).isNotEqualTo(ReleaseBlocks.of(shipped));
        assertThat(ReleaseBlocks.of(stone)).isEqualTo(ReleaseBlocks.of(synced(List.of(), List.of(climbable(1)))));
    }

    private GameData synced(List<PackedRegistry> registries, List<PackedTags> tags) {
        return protocols.withSyncedRegistries(shipped, registries, tags);
    }

    private static PackedRegistry biome(String name) {
        return new PackedRegistry(BIOMES, List.of(new PackedRegistryEntry(Identifier.parse(name), null)));
    }

    private static PackedTags climbable(int block) {
        return PackedTags.of(BLOCKS, Map.of(Identifier.parse("climbable"), List.of(block)));
    }
}
