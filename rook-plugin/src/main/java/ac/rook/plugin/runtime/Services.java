/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime;

import ac.rook.boot.RookContext;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.player.connection.transaction.id.PingIdPicker;
import ac.rook.plugin.api.alert.setting.AlertSettingEvents;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.player.PlayerChannel;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.paper.PaperProtocol;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.util.Random;

// what every part of the plugin uses
public record Services(
        JavaPlugin plugin,
        Path folder,
        Lifecycle lifecycle,
        RookProtocol rookProtocol,
        CheckRegistry registry,
        ConfigHolder config,
        ConfigReload reload,
        ServerPlaceholders serverPlaceholders,
        ServerName serverName,
        Registrations registrations,
        PaperRookChecks checks,
        PaperRookEvents events,
        AlertViewers alertViewers,
        PaperRookUsers users,
        PingIdPicker pingIds) {

    public static Services start(
            RookContext context,
            Lifecycle lifecycle,
            CheckRegistry registry,
            RookConfigReader reader,
            LoadedConfig files) {
        ConfigHolder config = new ConfigHolder(files.config());
        ConfigReload reload = new ConfigReload(reader, config, files.settings());
        ServerPlaceholders serverPlaceholders = new ServerPlaceholders();
        ServerName serverName = new ServerName(config, serverPlaceholders);
        RookProtocol rookProtocol = lifecycle
                .started(PaperProtocol.start(context.plugin(), PlayerChannel::hasClient), PaperProtocol::stop)
                .protocol();
        PaperRookChecks checks = new PaperRookChecks(registry, config);
        Registrations registrations = lifecycle.listen(new Registrations(context.plugin()));
        PaperRookEvents events = new PaperRookEvents(registrations);
        AlertViewers alertViewers = new AlertViewers(config, new AlertSettingEvents(events));
        PaperRookUsers users = lifecycle.listen(new PaperRookUsers(
                rookProtocol, events, checks, new StoredLevels(config), alertViewers, PacketClock::nanos));
        return new Services(
                context.plugin(),
                context.dataDirectory(),
                lifecycle,
                rookProtocol,
                registry,
                config,
                reload,
                serverPlaceholders,
                serverName,
                registrations,
                checks,
                events,
                alertViewers,
                users,
                new PingIdPicker(new Random()));
    }
}
