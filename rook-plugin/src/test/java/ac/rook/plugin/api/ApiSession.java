/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api;

import ac.rook.api.RookApi;
import ac.rook.api.user.RookUser;
import ac.rook.core.RookCore;
import ac.rook.core.alert.Alert;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.check.violation.Violations;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.core.mitigation.limit.ReachedLimit;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.transaction.id.PingIdPicker;
import ac.rook.core.player.connection.transaction.id.PingIdSource;
import ac.rook.core.recording.Recording;
import ac.rook.plugin.api.alert.PaperRookAlerts;
import ac.rook.plugin.api.alert.PluginAlerts;
import ac.rook.plugin.api.alert.setting.AlertSettingEvents;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.command.PaperRookSubcommands;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.ping.PaperRookPings;
import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import ac.rook.plugin.api.punishment.PaperRookPunishments;
import ac.rook.plugin.api.recording.PaperRookRecordings;
import ac.rook.plugin.api.recording.RecordedSession;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.request.PlayerAccess;
import ac.rook.plugin.api.setting.PaperRookSettings;
import ac.rook.plugin.api.setting.SettingBindings;
import ac.rook.plugin.api.setting.SettingEvents;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.mitigation.PaperMitigationActions;
import ac.rook.plugin.mitigation.PaperMitigationListener;
import ac.rook.plugin.mitigation.setback.ServerTeleports;
import ac.rook.plugin.player.violation.PaperViolationListener;
import ac.rook.plugin.punishment.PunishmentProcessor;
import ac.rook.plugin.punishment.external.RookCommands;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.staff.alert.AlertProcessor;
import ac.rook.plugin.staff.alert.send.AlertFormat;
import ac.rook.plugin.staff.alert.send.AlertSender;
import ac.rook.plugin.staff.alert.send.ChatAlertSender;
import ac.rook.plugin.staff.alert.shown.ShownMessage;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.network.payload.BrandPayload;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class ApiSession {

    public static final UUID PLAYER = new UUID(1, 2);
    public static final CheckInfo CHEAT = CheckInfo.of(CheckCategory.PACKET, "Cheat", "Flags every tick end");

    public static final CheckRegistry REGISTRY = new CheckRegistry(List.of(new RegisteredCheck(CHEAT, Cheat::new)));

    private static final long TICK_NANOS = 50_000_000L;

    private final Random random = new Random(1);
    private final TestPlugin rook = new TestPlugin("Rook");
    private final ConfigHolder config = new ConfigHolder(RookConfig.of(
            REGISTRY,
            Map.ofEntries(
                    Map.entry("server-name", "lobby"),
                    Map.entry("checks.punish", "true"),
                    Map.entry("alerts.combine-seconds", "0"),
                    Map.entry("commands.kick", "kick %rk_player% %rk_check%"),
                    Map.entry("commands.ban", "[ban] ban %rk_player% %rk_check% %rk_category% %rk_reason%"),
                    Map.entry("checks.cheat.punish.1.at", "2"),
                    Map.entry("checks.cheat.punish.1.run", "kick"),
                    Map.entry("checks.cheat.punish.2.at", "100"),
                    Map.entry("checks.cheat.punish.2.run", "ban"),
                    Map.entry("mods.Freecam.action", "silent"),
                    Map.entry("mods.Freecam.channels", "freecam:"))));
    private final ServerPlaceholders serverPlaceholders = new ServerPlaceholders();
    private final ServerName serverName = new ServerName(config, serverPlaceholders);
    private final Registrations registrations = new Registrations(rook.plugin());
    private final PaperRookEvents events = new PaperRookEvents(registrations);
    private final AlertViewers viewers = new AlertViewers(config, new AlertSettingEvents(events));
    private final List<Alert> sent = new CopyOnWriteArrayList<>();
    private final List<Player> online = new CopyOnWriteArrayList<>();
    private final OnlineViewers onlineViewers = new OnlineViewers(viewers, () -> online);
    private final List<CheckAlert> tested = new CopyOnWriteArrayList<>();
    private final CommandRegistry commands = new CommandRegistry(List.of());
    private final HeadlessProtocol platform = HeadlessProtocol.start(Logger.getLogger(ApiSession.class.getName()));
    private final RookProtocol rookProtocol = platform.protocol();
    private final Attachment<RookPlayer> players;
    private final RookCommands rookCommands = new RookCommands(() -> true, () -> nanos());
    private final PaperRookUsers users;
    private final AlertProcessor alerts;
    private final PaperRookPlaceholders placeholders;
    private final RookApi api;
    private final @Nullable RecordingService recordings;
    private HeadlessClient client;
    private long nanos;
    private float yaw;

    @Getter
    private int commandsSent;

    public ApiSession() {
        this(Recording.none());
    }

    public ApiSession(Recording recording) {
        this(recording, null);
    }

    public ApiSession(RecordedSession recorded) {
        this(Recording.none(), recorded);
    }

    private ApiSession(Recording recording, @Nullable RecordedSession recorded) {
        PaperRookChecks checks = new PaperRookChecks(REGISTRY, config);
        users = new PaperRookUsers(rookProtocol, events, checks, new StoredLevels(config), viewers, () -> nanos);
        alerts = new AlertProcessor(rook.plugin(), config, serverName, events, checks, viewers, List.of(new Sent()));
        PunishmentProcessor punishments =
                new PunishmentProcessor(rook.plugin(), serverName, events, checks, rookCommands);
        recordings = recorded != null
                ? recorded.service(rookProtocol, config, REGISTRY, new RecordingEvents(events, users))
                : null;
        players = RookCore.start(
                rookProtocol,
                REGISTRY,
                config,
                new RookCore.Platform(
                        recordings != null ? recordings.recordings() : _ -> recording,
                        new PaperViolationListener(events, checks, users, alerts, punishments, null, null),
                        new PaperMitigationListener(events, checks, users, alerts),
                        new PaperMitigationActions(rook.plugin(), rookProtocol, users, new ServerTeleports()),
                        PingIdSource.standard()));
        users.track(players, recordings != null ? recordings::joined : _ -> {});
        PluginAlerts pluginAlerts = new PluginAlerts(serverName);
        placeholders = new PaperRookPlaceholders(registrations, checks, serverName);
        ConfigReload files = new ConfigReload(null, config, Map.of());
        SettingBindings settings = new SettingBindings(checks);
        files.listen(new SettingEvents(events, settings));
        api = new PaperRookApi(
                registrations,
                serverName,
                checks,
                events,
                users,
                new PaperRookAlerts(onlineViewers, alerts, pluginAlerts),
                new PaperRookPunishments(config, punishments, pluginAlerts, users),
                recordings != null ? new PaperRookRecordings(registrations, recordings) : null,
                null,
                new PaperRookSubcommands(registrations, commands, () -> commandsSent++),
                placeholders,
                new PaperRookPings(registrations, new PingIdPicker(new Random(1))),
                new PaperRookSettings(registrations, config, files, settings));
    }

    public RookApi api() {
        return api;
    }

    public PaperRookEvents events() {
        return events;
    }

    public PaperRookUsers users() {
        return users;
    }

    // none but in a session that is recorded
    public @Nullable RecordingService recordings() {
        return recordings;
    }

    public long nanos() {
        return nanos;
    }

    public TestPlugin rook() {
        return rook;
    }

    public void onConnection(Consumer<ProtocolUser> task) {
        ProtocolUser user = client.user();
        rookProtocol.execute(user, () -> task.accept(user));
    }

    public PaperRookPlaceholders placeholders() {
        return placeholders;
    }

    public ServerPlaceholders serverPlaceholders() {
        return serverPlaceholders;
    }

    public ServerName serverName() {
        return serverName;
    }

    public RookCommands rookCommands() {
        return rookCommands;
    }

    public ConfigHolder config() {
        return config;
    }

    public List<Player> online() {
        return online;
    }

    public AlertViewers viewers() {
        return viewers;
    }

    public List<CheckAlert> sent() {
        return sentOf(CheckAlert.class);
    }

    public List<CheckAlert> tested() {
        return tested;
    }

    public List<ConnectionAlert> sentConnections() {
        return sentOf(ConnectionAlert.class);
    }

    // a hit the limits would cancel, true where it is taken
    public boolean limitAHit() {
        RookPlayer player = player();
        AtomicBoolean taken = new AtomicBoolean();
        rookProtocol.execute(
                client.user(),
                () -> taken.set(player.limits()
                        .apply(
                                new ReachedLimit(Limit.LAG_SPIKE, 3_050, 3_000),
                                LimitAction.ATTACK,
                                "no response for 3050 ms",
                                nanos)));
        return taken.get();
    }

    public void alertOfALastingMitigation() {
        RookPlayer player = player();
        alerts.alert(users.of(player), player, CHEAT, Mitigation.ATTACK_DAMAGE_LONG);
    }

    public List<String> console() {
        return rook.commands();
    }

    public CommandRegistry commands() {
        return commands;
    }

    public RookUser user() {
        return api.users().byUuid(PLAYER).orElseThrow();
    }

    public PlayerAccess access() {
        return new PlayerAccess(player(), rookProtocol, () -> nanos);
    }

    public void disable(TestPlugin plugin) {
        plugin.disable();
        registrations.disabled(plugin.plugin());
        users.disabled(plugin.plugin());
    }

    public RookPlayer player() {
        List<RookPlayer> found = new CopyOnWriteArrayList<>();
        rookProtocol.execute(client.user(), () -> found.add(client.user().require(players)));
        return found.getFirst();
    }

    private <A extends Alert> List<A> sentOf(Class<A> kind) {
        return sent.stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    public void advanceTo(long nanos) {
        this.nanos = nanos;
    }

    public void join() {
        client = new HeadlessClient(platform, rookProtocol, Release.V26_4, () -> nanos);
        client.join(PLAYER, "Steve");
    }

    public void serverTick() {
        RookPlayer player = player();
        rookProtocol.execute(client.user(), () -> player.serverTicks().serverTickStart(nanos));
    }

    public void serverTickEnd() {
        RookPlayer player = player();
        rookProtocol.execute(client.user(), () -> player.serverTicks().serverTickEnd(nanos));
    }

    public void tickEnd() {
        client.send(Play.Serverbound.CLIENT_TICK_END, _ -> {});
    }

    public void sendChannel(String channel) {
        client.send(
                Play.Serverbound.CUSTOM_PAYLOAD, payload -> payload.payload(PayloadType.REGISTER, List.of(channel)));
    }

    public void sendBrand(String brand) {
        client.send(
                Play.Serverbound.CUSTOM_PAYLOAD, payload -> payload.payload(PayloadType.BRAND, BrandPayload.of(brand)));
    }

    public void acceptTeleport(int id) {
        client.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(id);
            accept.position(Vector3d.of(0.0, 64.0, 0.0));
            accept.rotation(new Rotation(0.0F, 0.0F));
        });
    }

    public void moveTo(double x) {
        client.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, 64.0, 0.0));
            move.onGround(true);
        });
    }

    public void sendPongs() {
        client.sendPongs();
    }

    public void rotate(float yaw) {
        client.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> {
            move.rotation(new Rotation(yaw, 0.0F));
            move.onGround(true);
        });
    }

    // MouseHandler.turnPlayer and Entity.turn
    public void moveMouse(double sensitivity) {
        double scaled = sensitivity * 0.6F + 0.2F;
        double size = scaled * scaled * scaled * 8.0;
        for (int tick = 0; tick < 200; tick++) {
            yaw += (float) ((random.nextInt(41) - 20) * size) * 0.15F;
            nanos += TICK_NANOS;
            rotate(yaw);
            tickEnd();
        }
    }

    public void quit() {
        client.quit();
    }

    private final class Sent implements AlertSender {

        private final AlertSender chat = new ChatAlertSender(onlineViewers, new AlertFormat(config));

        @Override
        public void send(Alert alert) {
            sent.add(alert);
            chat.send(alert);
        }

        @Override
        public void sendVerbose(CheckAlert alert) {
            chat.sendVerbose(alert);
        }

        @Override
        public void show(ShownMessage message) {
            chat.show(message);
        }

        @Override
        public void sendTest(CheckAlert alert) {
            tested.add(alert);
        }
    }

    private static final class Cheat implements TickEndCheck {

        @Override
        public void tickEnd(RookPlayer player) {
            if (flag(player, "Fast", "tick") != Violations.NOT_FLAGGED) {
                player.mitigations().mitigate(Mitigation.ATTACK_SHORT);
            }
        }
    }
}
