/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.punishment;

import ac.rook.api.alert.RookPluginAlert;
import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.punishment.RookPunishments;
import ac.rook.api.user.RookUser;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.api.alert.PluginAlerts;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.punishment.PunishmentProcessor;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class PaperRookPunishments implements RookPunishments {

    private final ConfigHolder config;
    private final PunishmentProcessor processor;
    private final PluginAlerts pluginAlerts;
    private final PaperRookUsers users;

    public PaperRookPunishments(
            ConfigHolder config, PunishmentProcessor processor, PluginAlerts pluginAlerts, PaperRookUsers users) {
        this.config = config;
        this.processor = processor;
        this.pluginAlerts = pluginAlerts;
        this.users = users;
    }

    @Override
    public Map<String, RookPunishmentType> commands() {
        Map<String, RookPunishmentType> types = new LinkedHashMap<>();
        config.current().commands().forEach((name, command) -> types.put(name, PunishmentTypes.of(command.type())));
        return Collections.unmodifiableMap(types);
    }

    @Override
    public boolean punish(Plugin plugin, RookUser user, RookPunishmentType type, RookPluginAlert alert) {
        for (Map.Entry<String, PunishmentCommand> command :
                config.current().commands().entrySet()) {
            if (PunishmentTypes.of(command.getValue().type()) == type) {
                return punish(plugin, user, command.getKey(), command.getValue(), alert);
            }
        }
        throw new IllegalArgumentException("No command of the type " + type + " in checks.yml");
    }

    @Override
    public boolean punish(Plugin plugin, RookUser user, String name, RookPluginAlert alert) {
        PunishmentCommand command = config.current().commands().get(name);
        if (command == null) {
            throw new IllegalArgumentException("No command " + name + " in checks.yml");
        }
        return punish(plugin, user, name, command, alert);
    }

    private boolean punish(
            Plugin plugin, RookUser user, String name, PunishmentCommand command, RookPluginAlert alert) {
        if (!processor.punish(user, plugin, alert, pluginAlerts.of(plugin, user, alert), command)) {
            return false;
        }
        users.punished(user.uuid(), command.type(), name);
        return true;
    }
}
