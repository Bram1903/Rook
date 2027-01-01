/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.client;

import ac.rook.core.PlaySession;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.check.violation.ViolationListener;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ModTest {

    private final List<String> heard = new ArrayList<>();
    private Optional<String> cancelledBy = Optional.empty();

    @Test
    void aListedModFlagsAndDisconnects() {
        joinWithFreecam();

        assertThat(heard).containsExactly("found Freecam", "flag Mod", "disconnect Freecam");
    }

    @Test
    void aModAnotherPluginAllowsNeitherFlagsNorDisconnects() {
        cancelledBy = Optional.of("Staff");

        RookPlayer player = joinWithFreecam();

        assertThat(heard).containsExactly("found Freecam");
        assertThat(player.mods().found()).extracting(ListedMod::name).containsExactly("Freecam");
    }

    private RookPlayer joinWithFreecam() {
        CheckRegistry registry = CheckRegistry.standard();
        RookConfig config = RookConfig.of(
                registry,
                Map.of(
                        "checks.punish",
                        "true",
                        "mods.Freecam.channels",
                        "freecam:",
                        "mods.Freecam.action",
                        "disconnect"));
        PlaySession session = new PlaySession(Release.V26_4, registry, new ConfigHolder(config), new Listener());
        session.send(
                Play.Serverbound.CUSTOM_PAYLOAD,
                payload -> payload.payload(PayloadType.REGISTER, List.of("freecam:main")));
        for (int tick = 0; tick < 25; tick++) {
            session.advanceTo(tick * 50_000_000L);
            session.tickEnd();
        }
        return session.player();
    }

    private final class Listener implements ViolationListener {

        @Override
        public Optional<String> cancelledBy(RookPlayer player, ListedMod mod) {
            heard.add("found " + mod.name());
            return cancelledBy;
        }

        @Override
        public void flag(RookPlayer player, Violation violation, boolean alerts) {
            heard.add("flag " + violation.check().name());
        }

        @Override
        public void disconnect(RookPlayer player, ListedMod mod) {
            heard.add("disconnect " + mod.name());
        }
    }
}
