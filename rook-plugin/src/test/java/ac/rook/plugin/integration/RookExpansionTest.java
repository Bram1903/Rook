/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RookExpansionTest {

    private final ApiSession session = new ApiSession();
    private final RookExpansion expansion =
            new RookExpansion(new TestPlugin("Rook").plugin(), session.api().users(), session.placeholders());

    @Test
    void aTrackedPlayerHasEachValue() {
        session.join();
        session.tickEnd();

        assertThat(expansion.onRequest(player(ApiSession.PLAYER), "player")).isEqualTo("Steve");
        assertThat(expansion.onRequest(player(ApiSession.PLAYER), "violations_cheat"))
                .isEqualTo("1");
    }

    @Test
    void aPlayerRookDoesNotTrackHasEveryValueEmptyAndANameNoPlaceholderHasIsLeft() {
        assertThat(expansion.onRequest(player(ApiSession.PLAYER), "client")).isEmpty();
        assertThat(expansion.onRequest(null, "player")).isEmpty();
        assertThat(expansion.onRequest(null, "server_name")).isEqualTo("lobby");
        assertThat(expansion.onRequest(player(ApiSession.PLAYER), "nothing")).isNull();
    }

    private static OfflinePlayer player(UUID uuid) {
        return (OfflinePlayer) Proxy.newProxyInstance(
                OfflinePlayer.class.getClassLoader(),
                new Class<?>[] {OfflinePlayer.class},
                (_, method, _) -> method.getName().equals("getUniqueId") ? uuid : null);
    }
}
