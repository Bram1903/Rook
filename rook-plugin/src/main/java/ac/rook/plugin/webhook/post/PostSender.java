/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.post;

import ac.rook.api.user.RookUser;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import ac.rook.plugin.webhook.config.PostConfig;
import ac.rook.plugin.webhook.config.WebhookTarget;
import ac.rook.plugin.webhook.discord.DiscordMessage;
import ac.rook.plugin.webhook.discord.DiscordText;
import ac.rook.plugin.webhook.send.WebhookResult;
import ac.rook.plugin.webhook.send.WebhookSender;

import java.util.Optional;
import java.util.function.Consumer;

public record PostSender(
        PostConfig config,
        WebhookTarget target,
        WebhookSender webhook,
        ServerName server,
        ServerPlaceholders placeholders) {

    private static final String HEAD_URL = "https://mc-heads.net/avatar/%s/64";

    public DiscordText text(RookUser user) {
        return line(user)
                .put("player", user.name())
                .put("uuid", user.uuid().toString())
                .put("client", user.clientVersion().name())
                .put("server", server.get());
    }

    // for a line of a combined post, which has the values of the player once
    public DiscordText line(RookUser user) {
        return new DiscordText(placeholder -> placeholders.value(Optional.of(user.uuid()), placeholder));
    }

    public DiscordMessage message(RookUser user, DiscordText text) {
        return DiscordMessage.titled(text.markdown(config.title()))
                .sender(target.username(), target.avatar())
                .colour(config.colour())
                .picture(HEAD_URL.formatted(user.uuid()))
                .lines(text.lines(config.lines()))
                .footer(text.markdown(config.footer()))
                .ping(config.ping());
    }

    public void send(DiscordMessage message) {
        send(message, _ -> {});
    }

    public void sendAlert(DiscordMessage message) {
        webhook.addAlert(message.post());
    }

    public void send(DiscordMessage message, Consumer<WebhookResult> onResult) {
        webhook.add(message.post(), onResult);
    }
}
