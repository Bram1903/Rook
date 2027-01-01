/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.plugin.punishment.external.issuer.Issuer;
import ac.rook.plugin.punishment.external.issuer.RunningCommand;
import ac.rook.plugin.text.Placeholders;
import io.papermc.paper.ban.BanListType;
import io.papermc.paper.plugin.provider.classloader.ConfiguredPluginClassLoader;
import org.bukkit.BanEntry;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Optional;

public final class KickListener implements Listener {

    private final Plugin plugin;
    private final ExternalPunishments punishments;
    private final RunningCommand running;

    public KickListener(Plugin plugin, ExternalPunishments punishments, RunningCommand running) {
        this.plugin = plugin;
        this.punishments = punishments;
        this.running = running;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        punishment(event)
                .ifPresent(punishment -> punishments.add(event.getPlayer().getUniqueId(), punishment));
    }

    // the other causes are the server's upkeep, or the player leaving, such as a timeout
    private Optional<ExternalPunishment> punishment(PlayerKickEvent event) {
        return switch (event.getCause()) {
            case BANNED, IP_BANNED -> Optional.of(ban(event));
            case KICK_COMMAND -> Optional.of(kick(caller().orElse(ExternalPunishment.SERVER), event));
            case PLUGIN -> caller().map(plugin -> kick(plugin, event));
            default -> Optional.empty();
        };
    }

    private ExternalPunishment kick(String source, PlayerKickEvent event) {
        return new ExternalPunishment(
                source,
                RookPunishmentType.KICK,
                Placeholders.plain(event.reason()),
                running.issuerOfKick(source, event.getPlayer().getName()),
                Optional.empty());
    }

    private ExternalPunishment ban(PlayerKickEvent event) {
        Optional<BanEntry<?>> ban = entry(event);
        return new ExternalPunishment(
                caller().orElse(ExternalPunishment.SERVER),
                RookPunishmentType.BAN,
                ban.map(BanEntry::getReason).orElseGet(() -> Placeholders.plain(event.reason())),
                ban.flatMap(KickListener::issuer),
                ban.flatMap(KickListener::duration));
    }

    private static Optional<BanEntry<?>> entry(PlayerKickEvent event) {
        Player player = event.getPlayer();
        Server server = player.getServer();
        if (event.getCause() == PlayerKickEvent.Cause.BANNED) {
            return Optional.ofNullable(server.getBanList(BanListType.PROFILE).getBanEntry(player.getPlayerProfile()));
        }
        return Optional.ofNullable(player.getAddress())
                .map(address -> server.getBanList(BanListType.IP).getBanEntry(address.getAddress()));
    }

    private static Optional<Issuer> issuer(BanEntry<?> ban) {
        String source = ban.getSource();
        return Issuer.of(source, Bukkit.getPlayerExact(source) != null);
    }

    private static Optional<Duration> duration(BanEntry<?> ban) {
        return Optional.ofNullable(ban.getExpiration())
                .map(expires -> Duration.between(ban.getCreated().toInstant(), expires.toInstant()));
    }

    // the plugin whose code kicked the player, which only the stack has. Empty for a kick of Rook's
    private Optional<String> caller() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                .walk(frames -> frames.map(frame -> frame.getDeclaringClass().getClassLoader())
                        .filter(ConfiguredPluginClassLoader.class::isInstance)
                        .map(loader -> ((ConfiguredPluginClassLoader) loader).getPlugin())
                        .filter(found -> found != null && !found.equals(plugin))
                        .map(Plugin::getName)
                        .findFirst());
    }
}
