/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.plugin.webhook.http.Invite;
import ac.rook.plugin.webhook.http.WebhookAddress;

import java.util.Locale;
import java.util.Optional;

// address is empty where the url is missing or wrong
public record WebhookTarget(
        String name, Optional<WebhookAddress> address, Optional<Invite> invite, String username, String avatar) {

    private static final String DEFAULT_USERNAME = "Rook";
    private static final int MAX_USERNAME_LENGTH = 80;

    static WebhookTarget read(ConfigSection webhook, String name) {
        return new WebhookTarget(name, address(webhook), invite(webhook), username(webhook), avatar(webhook));
    }

    private static Optional<WebhookAddress> address(ConfigSection webhook) {
        String url = webhook.secret("url");
        Optional<WebhookAddress> address = WebhookAddress.of(url);
        if (address.isEmpty() && !url.isBlank()) {
            webhook.report("url", "expected the url of a Discord webhook");
        }
        return address;
    }

    private static Optional<Invite> invite(ConfigSection webhook) {
        String written = webhook.text("invite", "");
        Optional<Invite> invite = Invite.of(written);
        if (invite.isEmpty() && !written.isBlank()) {
            webhook.report("invite", "expected an invite such as https://discord.gg/abc");
        }
        return invite;
    }

    // https://docs.discord.com/developers/resources/webhook#create-webhook
    private static String username(ConfigSection webhook) {
        String username = webhook.text("username", DEFAULT_USERNAME).strip();
        String lowered = username.toLowerCase(Locale.ROOT);
        if (lowered.contains("discord") || lowered.contains("clyde")) {
            webhook.report("username", "Discord does not allow names that contain discord or clyde");
            return DEFAULT_USERNAME;
        }
        if (username.length() > MAX_USERNAME_LENGTH) {
            webhook.report("username", "longer than " + MAX_USERNAME_LENGTH + " characters");
            return DEFAULT_USERNAME;
        }
        return username;
    }

    private static String avatar(ConfigSection webhook) {
        String avatar = webhook.text("avatar", "").strip();
        if (!avatar.isEmpty() && !avatar.startsWith("https://")) {
            webhook.report("avatar", "expected an https url");
            return "";
        }
        return avatar;
    }
}
