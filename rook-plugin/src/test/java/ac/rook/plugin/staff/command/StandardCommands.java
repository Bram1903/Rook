/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.level.StoredLevels;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.file.write.RecordingCopy;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.core.recording.session.Recordings;
import ac.rook.core.recording.writer.RecordingWriter;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.diagnostics.lag.DebugLag;
import ac.rook.plugin.diagnostics.monitor.Monitor;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.RecordingThread;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.export.RecordingExports;
import ac.rook.plugin.recording.export.StaffExports;
import ac.rook.plugin.recording.export.UploadService;
import ac.rook.plugin.recording.open.WorkFolder;
import ac.rook.plugin.recording.request.RecordingRequests;
import ac.rook.plugin.recording.storage.RecordingStorage;
import ac.rook.plugin.recording.storage.TestStorageListener;
import ac.rook.plugin.recording.storage.local.LocalStorage;
import ac.rook.plugin.recording.storage.shared.RegisteredStore;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.replay.entry.ReplayEntry;
import ac.rook.plugin.replay.guest.HostedReplays;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.alert.viewer.ViewerListener;
import ac.rook.plugin.staff.command.alerts.AlertCommands;
import ac.rook.plugin.staff.command.debug.DebugCommands;
import ac.rook.plugin.staff.command.gui.GuiCommands;
import ac.rook.plugin.staff.command.info.HelpCommand;
import ac.rook.plugin.staff.command.info.InfoCommands;
import ac.rook.plugin.staff.command.record.RecordCommands;
import ac.rook.plugin.staff.command.replay.ReplayCommands;
import ac.rook.plugin.staff.command.server.ServerCommands;
import ac.rook.plugin.update.AvailableUpdate;
import ac.rook.plugin.webhook.WebhookRunner;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.user.ProtocolUser;
import io.netty.channel.embedded.EmbeddedChannel;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public final class StandardCommands implements AutoCloseable {

    private static final CheckRegistry CHECKS = CheckRegistry.standard();

    private final ConfigHolder config = new ConfigHolder(RookConfig.defaults(CHECKS));
    private final AlertViewers viewers = new AlertViewers(config, ViewerListener.none());
    private final Map<UUID, EmbeddedChannel> channels = new ConcurrentHashMap<>();
    private final RecordingService recordings;
    private final CommandRegistry registry;
    private final CommandTester tester;

    public StandardCommands(Path folder) {
        Plugin plugin = (Plugin)
                Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[] {Plugin.class}, (_, _, _) -> null);
        RookProtocol rookProtocol =
                HeadlessProtocol.start(Logger.getLogger("StandardCommands")).protocol();
        RookConfigReader reader = new RookConfigReader(folder, CHECKS, _ -> {});
        PaperRookEvents events = new PaperRookEvents(new Registrations(plugin));
        PaperRookUsers users = new PaperRookUsers(
                rookProtocol, events, new PaperRookChecks(CHECKS, config), new StoredLevels(config), viewers, () -> 0);
        RecordingWriter writer = RecordingWriter.start(new Codecs(Optional.empty()));
        Path root = folder.resolve("recordings");
        LocalStorage storage = new LocalStorage(
                root,
                new WorkFolder(root),
                config,
                new RecordingReader(new Codecs(Optional.empty())),
                new TestStorageListener());
        recordings = new RecordingService(
                Recordings.register(rookProtocol, writer, new NoFiles(), config, CHECKS),
                storage,
                new RecordingThread(),
                writer,
                new RecordingEvents(events, users),
                new RegisteredStore(),
                () -> {});
        RecordingRequests requests = new RecordingRequests(plugin, recordings, config);
        WebhookRunner webhooks = new WebhookRunner(plugin, events, null, null, () -> {
            throw new UnsupportedOperationException();
        });
        ConfigReload reload =
                new ConfigReload(reader, config, reader.readOrDefaults().settings());
        registry = CommandRegistry.of(
                GuiCommands.of(null, null),
                AlertCommands.of(config, viewers, users),
                InfoCommands.of(config, null, users),
                ServerCommands.of(config, reload, webhooks),
                RecordCommands.of(config, requests, recordings, exports(folder), List::of),
                ReplayCommands.of(config, replays(rookProtocol), viewers),
                DebugCommands.of(
                        config, new DebugLag(player -> channel(player.getUniqueId())), new Monitor(() -> 0, () -> 0)));
        registry.add(new RegisteredCommand(HelpCommand.INFO, new HelpCommand(config, registry, new AvailableUpdate())));
        tester = new CommandTester(registry, config);
    }

    private StaffExports exports(Path folder) {
        RecordingExports files = new RecordingExports(
                recordings.saved(), new RecordingCopy(new Codecs(Optional.empty())), folder.resolve("exports"));
        UploadService uploads = file -> URI.create("https://files.test/" + file.getFileName());
        return new StaffExports(config, recordings.saved(), files, uploads);
    }

    // where nobody watches one
    private Replays replays(RookProtocol rookProtocol) {
        Services rook = new Services(
                null, null, null, rookProtocol, CHECKS, config, null, null, null, null, null, null, null, null, null);
        ReplayEntry entry = new ReplayEntry(config, null, null);
        return new Replays(rook, recordings, entry, null, new HostedReplays(() -> 0), null);
    }

    public ConfigHolder config() {
        return config;
    }

    public AlertViewers viewers() {
        return viewers;
    }

    public Recordings recordings() {
        return recordings.recordings();
    }

    public RecordingStorage storage() {
        return recordings.storage();
    }

    public CommandRegistry registry() {
        return registry;
    }

    public CommandTester tester() {
        return tester;
    }

    public void reload(TestSender sender, int messages) throws InterruptedException {
        tester.run(sender, "rook reload");
        awaitMessages(sender, messages);
    }

    public EmbeddedChannel channel(UUID player) {
        return channels.computeIfAbsent(player, _ -> new EmbeddedChannel());
    }

    public void awaitMessages(TestSender sender, int messages) throws InterruptedException {
        for (int waited = 0; sender.messages().size() < messages; waited++) {
            if (waited == 500) {
                throw new AssertionError("Only received " + sender.messages());
            }
            Thread.sleep(10);
        }
    }

    @Override
    public void close() {
        recordings.close();
        channels.values().forEach(EmbeddedChannel::finishAndReleaseAll);
    }

    private static final class NoFiles implements RecordingFiles {

        @Override
        public Start start(ProtocolUser user) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Runnable end(ProtocolUser user, ClosedRecording closed) {
            return () -> {};
        }
    }
}
