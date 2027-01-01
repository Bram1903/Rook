/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import ac.rook.plugin.webhook.FakeTransport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookAddressTest {

    @Test
    void postsToTheWebhookAndItsThreadWithoutShowingEither() {
        WebhookAddress address =
                WebhookAddress.of(FakeTransport.URL + "?thread_id=77").orElseThrow();

        assertThat(address.uri())
                .hasToString(
                        "https://discord.com/api/v10/webhooks/1234/made-up-token?wait=true&with_components=true&thread_id=77");
        assertThat(address.toString()).doesNotContain("1234", "made-up-token");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "not a url",
                "http://discord.com/api/webhooks/1234/made-up-token",
                "https://example.com/api/webhooks/1234/made-up-token",
                "https://discord.com.example.com/api/webhooks/1234/made-up-token",
                "https://discord.com@example.com/api/webhooks/1234/made-up-token",
                "https://discord.com:8443/api/webhooks/1234/made-up-token",
                "https://discord.com/api/webhooks/1234",
                "https://discord.com/api/webhooks/1234/made-up-token/../../users"
            })
    void onlyAWebhookOfDiscordIsAccepted(String url) {
        assertThat(WebhookAddress.of(url)).isEmpty();
    }

    @Test
    void hidesAnAddressInAText() {
        assertThat(WebhookAddress.hidden("no webhook named " + FakeTransport.URL + " in it"))
                .isEqualTo("no webhook named https://discord.com/api/webhooks/… in it");
    }
}
