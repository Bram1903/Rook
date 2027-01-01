/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.server;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.WebhookText;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.staff.command.argument.Arguments;
import ac.rook.plugin.webhook.WebhookRunner;

final class WebhookCommand implements RookCommand {

    private final WebhookRunner webhooks;
    private final ConfigHolder config;

    private WebhookCommand(WebhookRunner webhooks, ConfigHolder config) {
        this.webhooks = webhooks;
        this.config = config;
    }

    static RegisteredCommand registered(WebhookRunner webhooks, ConfigHolder config) {
        CommandInfo info = CommandInfo.of("webhook test", "Send a test message to a Discord webhook")
                .argument(Arguments.oneOf("webhook", webhooks::names));
        return new RegisteredCommand(info, new WebhookCommand(webhooks, config));
    }

    @Override
    public void run(CommandCall call) {
        String name = call.text("webhook");
        WebhookText text = config.current().messages().command().webhook();
        webhooks.test(name, text.test(), result -> {
            if (result.sent()) {
                call.reply(text.sent(), "webhook", name);
            } else {
                call.reply(text.failed(), "webhook", name, "cause", result.cause());
            }
        });
    }
}
