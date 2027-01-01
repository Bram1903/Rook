/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InviteTest {

    @Test
    void anInviteIsReadAsDiscordWritesIt() {
        for (String written : new String[] {
            "https://discord.gg/abc-1", "discord.gg/abc-1", "https://discord.com/invite/abc-1/", "abc-1"
        }) {
            assertThat(Invite.of(written)).as(written).contains(new Invite("abc-1"));
        }
        assertThat(Invite.of("https://example.com/abc")).isEmpty();
        assertThat(Invite.of("")).isEmpty();
    }

    @Test
    void theBoostLevelIsReadFromDiscordsReply() {
        assertThat(HttpTransport.boostLevel("{\"guild\":{\"id\":\"42\",\"premium_tier\":2}}"))
                .hasValue(2);
        assertThat(HttpTransport.boostLevel("{\"code\":\"abc\"}")).isEmpty();
        assertThat(HttpTransport.boostLevel("not json")).isEmpty();
    }
}
