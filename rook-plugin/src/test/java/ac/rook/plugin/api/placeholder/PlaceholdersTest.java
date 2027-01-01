/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.placeholder;

import ac.rook.api.RookRegistration;
import ac.rook.api.placeholder.RookPlaceholders;
import ac.rook.api.user.RookUser;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceholdersTest {

    private final ApiSession session = new ApiSession();
    private final RookPlaceholders placeholders = session.api().placeholders();
    private final TestPlugin ranks = new TestPlugin("Ranks");
    private RookUser user;

    @BeforeEach
    void join() {
        session.join();
        user = session.user();
    }

    @Test
    void ofRookAreThePlayerAndTheLevelOfEachCheck() {
        session.tickEnd();

        assertThat(placeholders.value(user, "player")).contains("Steve");
        assertThat(placeholders.value(user, "uuid")).contains(ApiSession.PLAYER.toString());
        assertThat(placeholders.value(user, "client"))
                .contains(user.clientVersion().name());
        assertThat(placeholders.value(user, "violations_cheat")).contains("1");
        assertThat(placeholders.value(user, "violations_none")).isEmpty();
        assertThat(placeholders.value(user, "rank")).isEmpty();
        assertThat(placeholders.names())
                .containsExactly(
                        "player",
                        "uuid",
                        "client",
                        "version",
                        "brand",
                        "latency",
                        "flags",
                        "server_name",
                        "violations_cheat");
    }

    @Test
    void whatAClientWroteFormatsNothing() {
        session.sendBrand("§kfab<red>ric &c%player_name%");

        assertThat(placeholders.value(user, "brand")).contains("kfabredric cplayer_name");
        assertThat(placeholders.value(user, "flags")).contains("0");
        assertThat(placeholders.value(user, "server_name")).contains("lobby");
        assertThat(session.api().serverName()).isEqualTo("lobby");
    }

    @Test
    void aPluginAddsOneUntilItIsClosed() {
        RookRegistration registration =
                placeholders.register(ranks.plugin(), "rank", added -> added.name() + "'s rank");

        assertThat(placeholders.value(user, "rank")).contains("Steve's rank");
        assertThat(placeholders.names()).endsWith("rank");

        registration.close();
        assertThat(placeholders.value(user, "rank")).isEmpty();
    }

    @Test
    void aPluginsPlaceholdersLeaveWithIt() {
        placeholders.register(ranks.plugin(), "rank", _ -> "Admin");

        session.disable(ranks);

        assertThat(placeholders.value(user, "rank")).isEmpty();
    }

    @Test
    void aNameTakenOrNotAPluginsToHaveFails() {
        placeholders.register(ranks.plugin(), "rank", _ -> "Admin");

        assertThatThrownBy(() -> placeholders.register(new TestPlugin("Other").plugin(), "rank", _ -> ""))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("%rk_rank% is already registered by Ranks");
        assertThatThrownBy(() -> placeholders.register(ranks.plugin(), "player", _ -> ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> placeholders.register(ranks.plugin(), "violations_mine", _ -> ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> placeholders.register(ranks.plugin(), "Rank", _ -> ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aPlaceholderThatThrowsIsEmpty() {
        placeholders.register(ranks.plugin(), "rank", _ -> {
            throw new IllegalStateException("thrown by a test");
        });

        assertThat(placeholders.value(user, "rank")).isEmpty();
    }
}
