/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import ac.rook.plugin.webhook.discord.DiscordPost;

import java.io.IOException;
import java.util.OptionalInt;

public interface WebhookTransport extends AutoCloseable {

    WebhookResponse send(WebhookAddress address, DiscordPost post) throws IOException, InterruptedException;

    // the boost level of the server an invite leads to, empty where Discord does not say
    OptionalInt boostLevel(Invite invite) throws IOException, InterruptedException;

    @Override
    default void close() {}
}
