/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.server;

import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.webhook.WebhookRunner;

import java.util.List;

public final class ServerCommands {

    private ServerCommands() {}

    public static List<RegisteredCommand> of(ConfigHolder config, ConfigReload reload, WebhookRunner webhooks) {
        return List.of(
                new RegisteredCommand(ReloadCommand.INFO, new ReloadCommand(reload, config)),
                WebhookCommand.registered(webhooks, config));
    }
}
