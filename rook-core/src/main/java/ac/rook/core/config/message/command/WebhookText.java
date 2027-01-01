/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.command;

import ac.rook.core.config.message.Message;

import static ac.rook.core.config.message.Prefix.OFF;
import static ac.rook.core.config.message.Prefix.ON;

public record WebhookText(Message test, Message sent, Message failed) {

    public static final WebhookText DEFAULT = new WebhookText(
            Message.of("This webhook works"),
            ON.line("Sent a test message to <rk_webhook>"),
            OFF.line("Failed to send to <rk_webhook>: <rk_cause>"));
}
