/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.server;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.ReloadText;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.config.reload.SettingChange;
import ac.rook.plugin.config.yaml.Setting;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.webhook.http.WebhookAddress;

import java.io.IOException;
import java.util.List;

final class ReloadCommand implements RookCommand {

    static final CommandInfo INFO = CommandInfo.of("reload", "Reload the configuration");

    private static final int MAX_LINES = 20;
    private static final int MAX_VALUE_LENGTH = 40;

    private final ConfigReload files;
    private final ConfigHolder config;

    ReloadCommand(ConfigReload files, ConfigHolder config) {
        this.files = files;
        this.config = config;
    }

    @Override
    public void run(CommandCall call) {
        Thread.ofVirtual().name("Rook reload").start(() -> reload(call));
    }

    private void reload(CommandCall call) {
        try {
            reply(call, files.reload(null));
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to reload the config: {}", failure.getMessage());
            call.reply(text().failed(), "cause", String.valueOf(failure.getMessage()));
        }
    }

    private void reply(CommandCall call, List<SettingChange> changes) {
        ReloadText text = text();
        call.reply(changes.isEmpty() ? text.unchanged() : text.done());
        changes.stream().limit(MAX_LINES).forEach(change -> reply(call, text, change));
        if (changes.size() > MAX_LINES) {
            call.reply(text.more(), "count", Integer.toString(changes.size() - MAX_LINES));
        }
    }

    private static void reply(CommandCall call, ReloadText text, SettingChange change) {
        if (change.secret()) {
            call.reply(text.changedSecret(), "key", change.key());
            return;
        }
        String before = shown(change.before());
        String after = shown(change.after());
        call.reply(text.changed(), "key", change.key(), "before", before, "after", after);
    }

    private ReloadText text() {
        return config.current().messages().command().reload();
    }

    private static String shown(Setting setting) {
        String value = WebhookAddress.hidden(setting.value());
        return value.length() <= MAX_VALUE_LENGTH ? value : value.substring(0, MAX_VALUE_LENGTH) + "…";
    }
}
