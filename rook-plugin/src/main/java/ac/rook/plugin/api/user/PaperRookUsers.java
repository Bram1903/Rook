/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.user;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.user.RookDisconnectReason;
import ac.rook.api.user.RookUser;
import ac.rook.api.user.RookUsers;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.check.punishment.ExecutedPunishment;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.check.PaperRookViolations;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.exemption.PaperRookExemptions;
import ac.rook.plugin.api.mitigation.PaperRookMitigations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.user.event.PaperDisconnectEvent;
import ac.rook.plugin.api.user.event.PaperJoinEvent;
import ac.rook.plugin.api.user.event.PaperQuitEvent;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class PaperRookUsers implements RookUsers, Listener {

    private final Map<UUID, PaperRookUser> online = new ConcurrentHashMap<>();
    private final RookProtocol rookProtocol;
    private final PaperRookChecks checks;
    private final StoredLevels storedLevels;
    private final AlertViewers viewers;
    private final LongSupplier clock;
    private final EventListeners<PaperJoinEvent> joins;
    private final EventListeners<PaperDisconnectEvent> disconnects;
    private final EventListeners<PaperQuitEvent> quits;
    private final UserEvents events;

    private volatile @Nullable Attachment<RookPlayer> players;
    private volatile Consumer<ProtocolUser> joined = _ -> {};

    public PaperRookUsers(
            RookProtocol rookProtocol,
            PaperRookEvents events,
            PaperRookChecks checks,
            StoredLevels storedLevels,
            AlertViewers viewers,
            LongSupplier clock) {
        this.rookProtocol = rookProtocol;
        this.checks = checks;
        this.storedLevels = storedLevels;
        this.viewers = viewers;
        this.clock = clock;
        this.joins = events.listeners(PaperJoinEvent.class);
        this.disconnects = events.listeners(PaperDisconnectEvent.class);
        this.quits = events.listeners(PaperQuitEvent.class);
        this.events = UserEvents.of(events);
    }

    public static PlayerAccess access(RookUser user) {
        return ((PaperRookUser) user).access();
    }

    public static PaperRookMitigations mitigations(RookUser user) {
        return ((PaperRookUser) user).mitigations();
    }

    public static PaperRookExemptions exemptions(RookUser user) {
        return ((PaperRookUser) user).exemptions();
    }

    public static PaperRookViolations violations(RookUser user) {
        return ((PaperRookUser) user).violations();
    }

    public static PlayerStats stats(RookUser user) {
        return PlayerStats.of(access(user).player());
    }

    public static void replay(RookUser user, @Nullable RookReplay replay) {
        ((PaperRookUser) user).replay(replay);
    }

    public static Duration onlineTime(RookUser user) {
        return ((PaperRookUser) user).onlineTime();
    }

    // calls joined once for each connection, on its thread and after the join event
    public void track(Attachment<RookPlayer> players, Consumer<ProtocolUser> joined) {
        this.joined = joined;
        this.players = players;
        storedLevels.track(rookProtocol, players);
        rookProtocol.events().listen(players, UserEvent.JOIN, (player, _) -> join(player));
        rookProtocol.events().listen(players, UserEvent.DISCONNECT, (player, _) -> disconnect(player));
    }

    @Override
    public Optional<RookUser> byPlayer(Player player) {
        return byUuid(player.getUniqueId());
    }

    @Override
    public Optional<RookUser> byUuid(UUID uuid) {
        return Optional.ofNullable(online.get(uuid));
    }

    @Override
    public Optional<RookUser> byName(String name) {
        for (PaperRookUser user : online.values()) {
            if (user.name().equalsIgnoreCase(name)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<RookUser> online() {
        return List.copyOf(online.values());
    }

    public RookUser of(RookPlayer player) {
        PaperRookUser user = online.get(player.user().uniqueId());
        return user != null && user.of(player) ? user : user(player);
    }

    // on the connection's thread, and empty for a connection Rook does not check
    public Optional<RookUser> of(ProtocolUser user) {
        Attachment<RookPlayer> attached = players;
        RookPlayer player = attached == null ? null : user.get(attached);
        return player == null ? Optional.empty() : Optional.of(of(player));
    }

    public void punished(UUID uuid, PunishmentType type, String run) {
        PaperRookUser user = online.get(uuid);
        boolean clears = type == PunishmentType.KICK || type == PunishmentType.BAN;
        if (user != null) {
            ExecutedPunishment punishment = new ExecutedPunishment(type, run, clears);
            user.access().change((player, nanos) -> player.violations().punished(punishment, nanos));
        } else if (clears) {
            storedLevels.clear(uuid);
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        disabled(event.getPlugin());
    }

    public void disabled(Plugin plugin) {
        online.values().forEach(user -> user.pluginDisabled(plugin));
    }

    public void disconnected(RookPlayer player, RookDisconnectReason reason, String details) {
        if (!disconnects.empty()) {
            disconnects.call(new PaperDisconnectEvent(of(player), reason, details));
        }
    }

    private void join(RookPlayer player) {
        PaperRookUser current = online.get(player.user().uniqueId());
        if (current != null && current.of(player)) {
            return;
        }
        PaperRookUser user = user(player);
        PaperRookUser replaced = online.put(player.user().uniqueId(), user);
        if (replaced != null) {
            callQuit(replaced);
        }
        if (!joins.empty()) {
            joins.call(new PaperJoinEvent(user));
        }
        joined.accept(player.user());
    }

    private void disconnect(RookPlayer player) {
        String sent = player.user().closedFor();
        if (sent != null) {
            disconnected(player, RookDisconnectReason.INVALID_PACKET, sent);
        }
        player.mitigations().quit(clock.getAsLong());
        player.exemptions().quit(clock.getAsLong());
        player.connectionLimits().pausedConnection().quit();
        player.disconnected(true);
        PaperRookUser user = online.get(player.user().uniqueId());
        if (user != null && user.of(player) && online.remove(player.user().uniqueId(), user)) {
            callQuit(user);
        }
    }

    private void callQuit(RookUser user) {
        if (!quits.empty()) {
            quits.call(new PaperQuitEvent(user));
        }
    }

    private PaperRookUser user(RookPlayer player) {
        return new PaperRookUser(new PlayerAccess(player, rookProtocol, clock), checks, storedLevels, viewers, events);
    }
}
