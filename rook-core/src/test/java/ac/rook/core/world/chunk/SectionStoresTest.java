/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.RookCore;
import ac.rook.core.player.RookPlayerFactory;
import ac.rook.core.recording.session.IgnoredOutput;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocols;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

class SectionStoresTest {

    private final Protocols protocols = Protocols.load(getClass().getClassLoader());
    private final GameData shipped = HeadlessProtocol.data(Release.V26_4);
    private final SectionStores stores = new SectionStores();

    @Test
    void keepsNoMoreThanItsMost() {
        SectionStore first = stores.of(shipped);
        for (int block = 1; block < SectionStores.MAX_STORES; block++) {
            assertThat(stores.of(climbable(block))).isSameAs(stores.of(climbable(block)));
        }
        GameData past = climbable(SectionStores.MAX_STORES);

        assertThat(stores.of(past)).isNotSameAs(stores.of(past));
        assertThat(stores.of(shipped)).isSameAs(first);
    }

    @Test
    void hasEveryReleaseBeforeItsFirstPlayer() {
        HeadlessProtocol platform = HeadlessProtocol.start(Logger.getLogger("SectionStores"));
        SectionStores loaded = RookCore.loadReleases(platform.protocol());
        int size = loaded.size();
        for (Release release : Release.all()) {
            if (RookPlayerFactory.supports(release.protocol())) {
                loaded.of(platform.connect(release, new IgnoredOutput()).user().data());
            }
        }

        assertThat(size).isPositive();
        assertThat(loaded.size()).isEqualTo(size);
    }

    private GameData climbable(int block) {
        PackedTags tags =
                PackedTags.of(Identifier.parse("block"), Map.of(Identifier.parse("climbable"), List.of(block)));
        return protocols.withSyncedRegistries(shipped, List.of(), List.of(tags));
    }
}
