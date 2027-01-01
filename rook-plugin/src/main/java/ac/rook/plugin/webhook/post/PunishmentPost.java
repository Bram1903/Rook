/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.api.event.RookListenerBuilder;
import ac.rook.api.punishment.event.RookCheckPunishmentEvent;
import ac.rook.plugin.webhook.discord.DiscordText;

import java.util.Locale;

final class PunishmentPost extends WebhookPost<RookCheckPunishmentEvent> {

    private final PostSender sender;

    PunishmentPost(PostSender sender) {
        super(RookCheckPunishmentEvent.class);
        this.sender = sender;
    }

    // unlike the events of the other posts, this one is called on the player's connection thread
    @Override
    protected RookListenerBuilder<RookCheckPunishmentEvent> listener(
            RookListenerBuilder<RookCheckPunishmentEvent> listener) {
        return listener.async();
    }

    @Override
    protected void on(RookCheckPunishmentEvent event) {
        DiscordText text = sender.text(event.user())
                .put("type", event.type().name().toLowerCase(Locale.ROOT))
                .put("check", event.check().name())
                .put("category", CheckText.category(event.check()))
                .put("level", Integer.toString(event.violations()))
                .put("details", CheckText.details(event.reason(), event.details()))
                .put("command", event.command());
        sender.send(sender.message(event.user(), text));
    }
}
