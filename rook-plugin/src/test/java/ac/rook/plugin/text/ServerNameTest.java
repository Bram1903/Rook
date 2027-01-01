/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ServerNameTest {

    private final ConfigHolder config = new ConfigHolder(named("%server_name%"));
    private final ServerPlaceholders placeholders = new ServerPlaceholders();
    private final ServerName name = new ServerName(config, placeholders);

    @Test
    void isFilledOnceForEachConfigAndAgainWhenRefreshed() {
        AtomicInteger filled = new AtomicInteger();
        assertThat(name.get()).isEqualTo("%server_name%");

        placeholders.source((_, _) -> "§alobby-" + filled.incrementAndGet());
        name.refresh();
        assertThat(name.get()).isEqualTo("lobby-1");
        assertThat(name.get()).isEqualTo("lobby-1");

        config.swap(named("eu %server_name%"));
        assertThat(name.get()).isEqualTo("eu lobby-2");
    }

    @Test
    void aPlaceholderThatReadsTheNameOrThrowsEnds() {
        placeholders.source((_, _) -> name.get() + "!");
        name.refresh();
        assertThat(name.get()).isEqualTo("%server_name%!");

        placeholders.source((_, _) -> {
            throw new IllegalStateException("thrown by a test");
        });
        name.refresh();
        assertThat(name.get()).isEqualTo("%server_name%");
    }

    private static RookConfig named(String name) {
        return RookConfig.of(CheckRegistry.standard(), Map.of("server-name", name));
    }
}
