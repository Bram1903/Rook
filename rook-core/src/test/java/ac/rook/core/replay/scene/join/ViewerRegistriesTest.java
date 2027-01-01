/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.join;

import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ViewerRegistriesTest {

    private final Protocols protocols = Protocols.load(getClass().getClassLoader());

    @Test
    void entriesMayBeInAnotherOrderOrMissing() {
        assertThat(canShow(sent("cow_variant", "cold", "temperate", "warm"), sent("cow_variant", "temperate", "added")))
                .isTrue();
        assertThat(canShow(sent("world_clock", "overworld", "the_end"), sent("world_clock", "the_end", "overworld")))
                .isTrue();
    }

    @Test
    void theViewerNeedsEveryClock() {
        assertThat(canShow(sent("world_clock", "overworld", "added"), sent("world_clock", "overworld")))
                .isFalse();
    }

    @Test
    void theViewerNeedsAnEntryToReplaceAMissingOne() {
        assertThat(canShow(sent("cow_variant", "cold"), sent("cow_variant"))).isFalse();
    }

    @Test
    void aTranslatorNeedsTheOrderItStartedWith() {
        GameData started = sent("cow_variant", "cold", "temperate");
        assertThat(ViewerRegistries.same(new RecordedWorld(sent("cow_variant", "cold", "temperate")), started))
                .isTrue();
        assertThat(ViewerRegistries.same(new RecordedWorld(sent("cow_variant", "temperate", "cold")), started))
                .isFalse();
    }

    private static boolean canShow(GameData recorded, GameData viewer) {
        return ViewerRegistries.canShow(new RecordedWorld(recorded), viewer);
    }

    private GameData sent(String registry, String... entries) {
        List<PackedRegistryEntry> packed = Stream.of(entries)
                .map(entry -> new PackedRegistryEntry(Identifier.parse(entry), null))
                .toList();
        return protocols.withSyncedRegistries(
                HeadlessProtocol.data(Release.V26_2),
                List.of(new PackedRegistry(Identifier.parse(registry), packed)),
                List.of());
    }
}
