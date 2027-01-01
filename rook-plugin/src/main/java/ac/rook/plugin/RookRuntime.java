/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin;

import ac.rook.boot.RookBootstrap;
import ac.rook.boot.RookContext;
import ac.rook.core.BuildInfo;
import ac.rook.core.JarPreloader;
import ac.rook.core.RookLogger;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.plugin.api.ApiBinding;
import ac.rook.plugin.api.PaperRookApi;
import ac.rook.plugin.api.alert.PaperRookAlerts;
import ac.rook.plugin.api.alert.PluginAlerts;
import ac.rook.plugin.api.command.PaperRookSubcommands;
import ac.rook.plugin.api.ping.PaperRookPings;
import ac.rook.plugin.api.placeholder.PaperRookPlaceholders;
import ac.rook.plugin.api.punishment.PaperRookPunishments;
import ac.rook.plugin.api.recording.PaperRookRecordings;
import ac.rook.plugin.api.replay.PaperRookReplays;
import ac.rook.plugin.api.setting.PaperRookSettings;
import ac.rook.plugin.api.setting.SettingBindings;
import ac.rook.plugin.api.setting.SettingEvents;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.diagnostics.metrics.Installation;
import ac.rook.plugin.diagnostics.metrics.MetricValues;
import ac.rook.plugin.diagnostics.metrics.RookMetrics;
import ac.rook.plugin.integration.Integrations;
import ac.rook.plugin.player.Players;
import ac.rook.plugin.punishment.Punishments;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.event.StorageEvents;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.runtime.Lifecycle;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.runtime.console.ConsoleBanner;
import ac.rook.plugin.staff.StaffTools;
import ac.rook.plugin.staff.alert.Alerts;
import ac.rook.plugin.staff.alert.send.StorageAlertSender;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.text.BuildText;
import ac.rook.plugin.update.AvailableUpdate;
import ac.rook.plugin.update.UpdateCheck;
import ac.rook.plugin.webhook.WebhookRunner;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

// Rook on a server, started by its own plugin or by the loader
public final class RookRuntime implements RookBootstrap {

    private RookContext context;
    private Lifecycle lifecycle;

    @Override
    public void load(RookContext context) {
        this.context = context;
        this.lifecycle = new Lifecycle(context.plugin());
        JarPreloader preloaded = JarPreloader.preload(RookRuntime.class);
        RookLogger.LOG.debug("Preloaded {} classes, {} failed to load", preloaded.loaded(), preloaded.failed());
    }

    @Override
    public void enable() {
        long started = System.nanoTime();
        showBanner();
        CheckRegistry registry = CheckRegistry.standard();
        Path folder = context.dataDirectory();
        RookConfigReader reader = new RookConfigReader(folder, registry, RookLogger.LOG::warn);
        LoadedConfig files = reader.readOrDefaults();

        Services rook = Services.start(context, lifecycle, registry, reader, files);
        WebhookRunner webhooks = createWebhooks(rook);
        RecordingService recordings = startRecordings(rook, files);
        webhooks.deleteRecordings(file -> deleteSent(recordings, file));
        Alerts alerts = Alerts.start(rook);
        Punishments punishments = Punishments.start(rook);
        Players players = Players.start(rook, recordings, alerts.processor(), punishments.processor());
        GuiRunner guis = GuiRunner.start(rook);
        Replays replays = Replays.start(rook, players.online(), recordings, guis, alerts.viewers());
        AvailableUpdate update = new AvailableUpdate();
        CommandRegistry commands =
                StaffTools.start(rook, guis, players.online(), recordings, webhooks, replays, update);
        PaperRookPlaceholders placeholders =
                new PaperRookPlaceholders(rook.registrations(), rook.checks(), rook.serverName());
        Integrations.start(rook, players, punishments.commands(), placeholders);
        startMetrics(rook);
        startWebhooks(rook, webhooks, files);
        if (!context.startedByLoader()) {
            UpdateCheck.start(rook, files, update);
        }
        bindApi(rook, recordings, replays, alerts, punishments, commands, placeholders);
        RookLogger.LOG.info("Loaded in {} ms", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
    }

    @Override
    public void disable() {
        lifecycle.stop();
    }

    // created first, so it stops last and still posts the events of the stop
    private WebhookRunner createWebhooks(Services rook) {
        return lifecycle.started(
                WebhookRunner.toDiscord(rook.plugin(), rook.events(), rook.serverName(), rook.serverPlaceholders()),
                WebhookRunner::stop);
    }

    // started last, since it listens to the events of the others
    private void startWebhooks(Services rook, WebhookRunner webhooks, LoadedConfig files) {
        webhooks.reload(files.webhooks());
        rook.reload().listen((read, _) -> webhooks.reload(read.webhooks()));
    }

    private RecordingService startRecordings(Services rook, LoadedConfig files) {
        StorageAlertSender alerts = new StorageAlertSender(rook.config(), Bukkit::getOnlinePlayers);
        StorageEvents storageEvents = new StorageEvents(rook.events(), alerts);
        RecordingEvents events = new RecordingEvents(rook.events(), rook.users());
        RecordingService recordings = lifecycle.started(
                RecordingService.start(rook, files.storage(), storageEvents, events), RecordingService::stop);
        lifecycle.started(storageEvents, StorageEvents::stop);
        rook.reload().use(config -> recordings.recordings().reloaded(config, PacketClock.nanos()));
        return recordings;
    }

    private static void deleteSent(RecordingService recordings, Path file) {
        try {
            recordings.storage().deleteSent(file);
        } catch (IOException failure) {
            RookLogger.LOG.warn("Failed to delete recording {}: {}", file.getFileName(), failure.toString());
        }
    }

    private void startMetrics(Services rook) {
        Installation installation = new Installation(
                context.plugin().getName(), context.plugin().getPluginMeta().getVersion());
        MetricValues values = new MetricValues(installation, rook.registry(), rook.config(), rook.users());
        lifecycle.started(RookMetrics.start(rook.plugin(), values), RookMetrics::stop);
    }

    private void bindApi(
            Services rook,
            RecordingService recordings,
            Replays replays,
            Alerts alerts,
            Punishments punishments,
            CommandRegistry commands,
            PaperRookPlaceholders placeholders) {
        PluginAlerts pluginAlerts = new PluginAlerts(rook.serverName());
        SettingBindings settings = new SettingBindings(rook.checks());
        rook.reload().listen(new SettingEvents(rook.events(), settings));
        PaperRookApi api = new PaperRookApi(
                rook.registrations(),
                rook.serverName(),
                rook.checks(),
                rook.events(),
                rook.users(),
                new PaperRookAlerts(alerts.online(), alerts.processor(), pluginAlerts),
                new PaperRookPunishments(rook.config(), punishments.processor(), pluginAlerts, rook.users()),
                new PaperRookRecordings(rook.registrations(), recordings),
                new PaperRookReplays(rook, replays),
                new PaperRookSubcommands(rook.registrations(), commands, () -> sendCommands(rook.plugin())),
                placeholders,
                new PaperRookPings(rook.registrations(), rook.pingIds()),
                new PaperRookSettings(rook.registrations(), rook.config(), rook.reload(), settings));
        ApiBinding.bind(lifecycle.started(api, _ -> ApiBinding.unbind()));
    }

    // a client completes commands from the last it was sent
    private static void sendCommands(Plugin rook) {
        if (rook.isEnabled()) {
            for (Player player : List.copyOf(rook.getServer().getOnlinePlayers())) {
                player.getScheduler().run(rook, _ -> player.updateCommands(), null);
            }
        }
    }

    private void showBanner() {
        ConsoleBanner banner = new ConsoleBanner(BuildText.current());
        banner.line("API", BuildInfo.API_VERSION);
        banner.line("Author", String.join(", ", context.plugin().getPluginMeta().getAuthors()));
        RookLogger.LOG.info(banner.text());
    }
}
