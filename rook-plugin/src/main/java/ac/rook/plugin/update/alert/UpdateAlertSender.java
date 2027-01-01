/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.update.alert;

import ac.rook.core.RookLogger;
import ac.rook.core.config.ConfigHolder;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.update.AvailableUpdate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

// to the console and to each of the staff, once for each new build
public final class UpdateAlertSender {

    private static final UUID CONSOLE = new UUID(0, 0);

    private final BuildVersion installed;
    private final AvailableUpdate available;
    private final ConfigHolder config;
    private final Supplier<Collection<? extends Player>> online;
    private final Map<UUID, BuildVersion> sent = new HashMap<>();

    public UpdateAlertSender(
            BuildVersion installed,
            AvailableUpdate available,
            ConfigHolder config,
            Supplier<Collection<? extends Player>> online) {
        this.installed = installed;
        this.available = available;
        this.config = config;
        this.online = online;
    }

    public void send() {
        available
                .build()
                .filter(build -> markSent(CONSOLE, build))
                .ifPresent(build -> RookLogger.LOG.info(
                        "Version {} is available. This server is running {}: {}",
                        build.version(),
                        installed,
                        build.page()));
        for (Player player : List.copyOf(online.get())) {
            send(player);
        }
    }

    void send(Player player) {
        available
                .visibleTo(player)
                .filter(build -> markSent(player.getUniqueId(), build))
                .ifPresent(build -> player.sendMessage(text(build)));
    }

    // false where they had it, also where it was withdrawn in between. A join and a check can be at the same time
    private synchronized boolean markSent(UUID receiver, PublishedBuild build) {
        BuildVersion before = sent.getOrDefault(receiver, installed);
        if (build.version().compareTo(before) <= 0) {
            return false;
        }
        sent.put(receiver, build.version());
        return true;
    }

    private Component text(PublishedBuild build) {
        return Placeholders.message(
                        config.current().messages().alert().update(),
                        "version",
                        build.version().toString(),
                        "installed",
                        installed.toString())
                .clickEvent(ClickEvent.openUrl(build.page().toString()));
    }
}
