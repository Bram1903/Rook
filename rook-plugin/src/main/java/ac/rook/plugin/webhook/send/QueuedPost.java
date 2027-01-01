/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

import ac.rook.plugin.webhook.discord.DiscordPost;

import java.util.function.Consumer;

record QueuedPost(DiscordPost post, boolean alert, Consumer<WebhookResult> onResult) {

    void complete(WebhookResult result) {
        onResult.accept(result);
    }
}
