/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay;

import ac.rook.api.replay.RookReplay;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.plugin.player.OnlinePlayers;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.saved.SavedRecordings;
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.EntryMessages;
import ac.rook.plugin.replay.entry.EntryRules;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.ReplayEntry;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.replay.file.OpenedReplay;
import ac.rook.plugin.replay.file.RecordingNames;
import ac.rook.plugin.replay.file.ReplayJoins;
import ac.rook.plugin.replay.file.ReplayOpener;
import ac.rook.plugin.replay.guest.Guests;
import ac.rook.plugin.replay.guest.HostedReplays;
import ac.rook.plugin.replay.guest.Invitations;
import ac.rook.plugin.replay.screen.ReplayScreens;
import ac.rook.plugin.replay.session.WatchSessions;
import ac.rook.plugin.replay.viaversion.ViaVersionTranslators;
import ac.rook.plugin.runtime.Lifecycle;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.gui.open.GuiRunner;
import ac.rook.plugin.text.Placeholders;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class Replays {

    private final Services rook;
    private final ReplayEntry entry;
    private final WatchSessions sessions;
    private final HostedReplays hosted;

    @Getter
    private final Guests guests;

    @Getter
    private final Invitations invitations;

    @Getter
    private final RecordingNames names;

    private final ReplayOpener opener;

    public Replays(
            Services rook,
            RecordingService recordings,
            ReplayEntry entry,
            WatchSessions sessions,
            HostedReplays hosted,
            Invitations invitations) {
        ReplayJoins joins = new ReplayJoins(rook.rookProtocol(), new ViaVersionTranslators(rook.plugin()));
        SavedRecordings saved = recordings.saved();

        this.rook = rook;
        this.entry = entry;
        this.sessions = sessions;
        this.hosted = hosted;
        this.guests = new Guests(rook, entry, sessions, hosted);
        this.invitations = invitations;
        this.names = new RecordingNames(saved);
        this.opener = new ReplayOpener(rook.rookProtocol(), rook.config(), saved, joins);
    }

    public static Replays start(
            Services rook, OnlinePlayers online, RecordingService recordings, GuiRunner guis, AlertViewers viewers) {
        Lifecycle lifecycle = rook.lifecycle();
        ReplayEntry entry = new ReplayEntry(rook.config(), online, new EntryRules(recordings.recordings()));
        HostedReplays hosted = new HostedReplays(PacketClock::nanos);
        Invitations invitations = new Invitations(rook, entry, hosted);
        ReplayScreens screens = new ReplayScreens(rook, guis, viewers, invitations);
        WatchSessions sessions = new WatchSessions(rook, recordings.recordings(), screens);
        lifecycle.listen(sessions.protectionListener());
        Replays replays = new Replays(rook, recordings, entry, sessions, hosted, invitations);
        lifecycle.started(sessions, WatchSessions::stop);
        return replays;
    }

    // on the player's thread. The replay starts once its recording is open
    public void watch(Player player, String recording, Duration from) {
        entry.watcher(player)
                .ifPresentOrElse(
                        watcher -> watch(watcher, recording, from, new EntryMessages(player)),
                        () -> player.sendMessage(Placeholders.message(text().unsupported())));
    }

    public void watch(Watcher watcher, String recording, Duration from, EntryListener listener) {
        entry.start(watcher).ifPresentOrElse(listener::failed, () -> open(watcher, recording, from, listener));
    }

    // returns why not, and is empty where it did
    public Optional<Component> seek(Player player, Duration to) {
        Optional<ReplayViewer> viewer = viewer(player);
        if (viewer.isEmpty()) {
            return Optional.of(Placeholders.message(text().notWatching()));
        }
        if (hosted.of(player.getUniqueId()).isEmpty()) {
            return Optional.of(Placeholders.message(text().onlyHost()));
        }
        viewer.get().seek(to);
        return Optional.empty();
    }

    public List<RookReplay> active() {
        return sessions.replays().list();
    }

    public boolean watches(Player player) {
        return entry.watches(player);
    }

    // returns whether it shows now, and is empty where they watch nothing
    public Optional<Boolean> toggleHud(Player player) {
        return viewer(player).map(ReplayViewer::toggleHud);
    }

    public boolean leave(Player player) {
        Optional<ReplayViewer> viewer = viewer(player);
        viewer.ifPresent(ReplayViewer::leave);
        return viewer.isPresent();
    }

    private Optional<ReplayViewer> viewer(Player player) {
        return entry.watcher(player).flatMap(sessions::viewer);
    }

    // the replay runs on this thread until it ends
    private void open(Watcher watcher, String recording, Duration from, EntryListener listener) {
        Thread.ofVirtual().name("Rook Replay").start(() -> {
            try {
                opener.play(
                        recording,
                        from,
                        watcher.user(),
                        watcher.player()::sendMessage,
                        opened -> open(watcher, opened, listener));
            } finally {
                entry.end(watcher);
                listener.ended();
            }
        });
    }

    private void open(Watcher watcher, OpenedReplay opened, EntryListener listener) {
        switch (opened) {
            case OpenedReplay.Failed failed -> listener.failed(failed.denial());
            case OpenedReplay.Ready ready ->
                watcher.run(rook.plugin(), () -> enter(watcher, ready, listener), ready::stop);
        }
    }

    private void enter(Watcher watcher, OpenedReplay.Ready ready, EntryListener listener) {
        UUID host = watcher.player().getUniqueId();
        hosted.start(host, ready);
        Optional<ReplayDenial> denial = entry.denial(watcher)
                .or(() -> sessions.enter(watcher, ready.forHost(), listener, () -> hosted.end(host, ready)));
        if (denial.isPresent()) {
            hosted.end(host, ready);
            listener.failed(denial.get());
            ready.stop();
        } else {
            ready.remarks().forEach(watcher.player()::sendMessage);
        }
    }

    private ReplayText text() {
        return rook.config().current().messages().command().replay();
    }
}
