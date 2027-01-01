/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationRunnerTest {

    private final Set<String> enabled = new HashSet<>(Set.of("Broken", "Ranks"));
    private final List<String> calls = new ArrayList<>();
    private final PluginManager plugins = (PluginManager) Proxy.newProxyInstance(
            PluginManager.class.getClassLoader(),
            new Class<?>[] {PluginManager.class},
            (_, _, arguments) -> enabled.contains(arguments[0]));
    private final IntegrationRunner integrations = new IntegrationRunner(
            plugins,
            List.of(
                    new SupportedPlugin("Broken", () -> {
                        throw new NoClassDefFoundError("thrown by a test");
                    }),
                    new SupportedPlugin("Ranks", () -> new Recorded("Ranks")),
                    new SupportedPlugin("Bans", () -> new Recorded("Bans"))));

    @Test
    void eachStartsAndEndsWithItsPluginAndOneThatFailsLeavesTheOthers() {
        integrations.start();
        assertThat(calls).containsExactly("start Ranks");

        integrations.start("Bans");
        integrations.start("Bans");
        integrations.stop("Ranks");
        integrations.stop();

        assertThat(calls).containsExactly("start Ranks", "start Bans", "stop Ranks", "stop Bans");
    }

    private final class Recorded implements Integration {

        private final String name;

        private Recorded(String name) {
            this.name = name;
        }

        @Override
        public void start() {
            calls.add("start " + name);
        }

        @Override
        public void stop() {
            calls.add("stop " + name);
        }
    }
}
