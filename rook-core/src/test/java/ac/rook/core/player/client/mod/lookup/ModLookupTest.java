/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.PlaySession;
import ac.rook.core.check.impl.inventory.menu.MenuClosed;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// AnvilScreen.resize sends an empty name and then the last one again, to the anvil of the lookup as well
class ModLookupTest {

    private static final String SHOWN = "0|key.jump";

    private final List<CheckInfo> flagged = new ArrayList<>();
    private final WorldSession world = new WorldSession(session());

    @Test
    void theClearedNameIsOfTheLookup() {
        assertThat(reachesTheServer(SHOWN)).isFalse();
        assertThat(reachesTheServer("")).isFalse();
        assertThat(reachesTheServer(SHOWN)).isFalse();
        assertThat(flagged).isEmpty();
    }

    @Test
    void anEmptyNameAfterItIsNot() {
        world.confirmed(() -> {});

        rename("");
        assertThat(flagged).containsExactly(MenuClosed.INFO);
    }

    private boolean reachesTheServer(String name) {
        int before = world.session().toServer().size();
        rename(name);
        return world.session().toServer().size() > before;
    }

    private void rename(String name) {
        world.session().send(Play.Serverbound.RENAME_ITEM, rename -> rename.name(name));
    }

    private PlaySession session() {
        CheckRegistry registry = CheckRegistry.standard();
        return new PlaySession(
                Release.V1_21_11,
                registry,
                new ConfigHolder(RookConfig.of(registry, Map.of("mods.Jump.keybinds", "key.jump"))),
                new ViolationListener() {
                    @Override
                    public void flag(RookPlayer player, Violation violation, boolean alerts) {
                        flagged.add(violation.check());
                    }
                });
    }
}
