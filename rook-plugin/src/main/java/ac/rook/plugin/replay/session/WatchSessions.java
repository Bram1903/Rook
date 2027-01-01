/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.session;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.RookReplayFailure;
import ac.rook.api.user.RookUser;
import ac.rook.core.RookLogger;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.exemption.Exempt;
import ac.rook.core.exemption.Exemption;
import ac.rook.core.exemption.ExemptionScope;
import ac.rook.core.recording.session.Recordings;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.scene.shared.SharedReplay;
import ac.rook.core.replay.viewer.ReplayRequest;
import ac.rook.core.replay.viewer.ReplayViewer;
import ac.rook.core.replay.viewer.ReplayViewers;
import ac.rook.core.replay.viewer.ViewerServer;
import ac.rook.plugin.api.replay.ActiveReplays;
import ac.rook.plugin.api.replay.PaperReplay;
import ac.rook.plugin.api.request.PluginRequester;
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.replay.screen.ReplayScreens;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.user.ProtocolUser;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// the players who watch a replay, who stay in the world of the server
public final class WatchSessions {

    private static final String REASON = "watching a replay";
    private static final int MAX_ENTRY_TICKS = 20;

    private final Services rook;
    private final Recordings recordings;
    private final ViewerProtection viewerProtection;
    private final ReplayEvents events;
    private final ReplayScreens screens;
    private final ServerWorld world;
    private final ReplayViewers viewers;

    @Getter
    private final ActiveReplays replays = new ActiveReplays();

    private final Map<SharedReplay, PaperReplay> hosted = new ConcurrentHashMap<>();

    public WatchSessions(Services rook, Recordings recordings, ReplayScreens screens) {
        this.rook = rook;
        this.recordings = recordings;
        this.viewerProtection = new ViewerProtection(rook.plugin());
        this.events = new ReplayEvents(rook.events(), replays);
        this.screens = screens;
        this.world = new ServerWorld(rook.plugin());
        this.viewers = new ReplayViewers(rook.rookProtocol());
    }

    public Listener protectionListener() {
        return new ProtectionListener(viewerProtection);
    }

    // on the player's thread. Returns why a plugin did not let them. ended runs on any thread once the replay is over
    public Optional<ReplayDenial> enter(Watcher watcher, ViewedReplay replay, EntryListener listener, Runnable ended) {
        RookUser user = rook.users().of(watcher.checked());
        PaperReplay entered =
                replay.hosted() ? new PaperReplay(replay.file(), replay.player(), user) : hosted.get(replay.shared());
        if (entered == null) {
            return Optional.of(ReplayDenial.of(
                    RookReplayFailure.REPLAY_ENDED, text().invite().ended()));
        }
        Optional<ReplayDenial> cancelled = events.enter(user, entered)
                .map(plugin -> ReplayDenial.of(RookReplayFailure.CANCELLED, text().cancelled(), "plugin", plugin));
        if (cancelled.isEmpty()) {
            if (replay.hosted()) {
                hosted.put(replay.shared(), entered);
            }
            start(watcher, user, replay, entered, listener, ended);
        }
        return cancelled;
    }

    // whether it still runs, as a plugin may have an old one
    public boolean runs(SharedReplay shared, RookReplay replay) {
        return hosted.get(shared) == replay;
    }

    public Optional<ReplayViewer> viewer(Watcher watcher) {
        return viewers.of(watcher.user());
    }

    public void stop() {
        viewers.stop();
        kickAll();
    }

    void run(Watcher watcher, Runnable task) {
        Plugin plugin = rook.plugin();
        if (plugin.isEnabled()) {
            watcher.player().getScheduler().run(plugin, _ -> task.run(), null);
        }
    }

    void endRecording(ProtocolUser user, long nanos) {
        recordings.execute(user, session -> recordings.end(session, REASON, nanos));
    }

    void sendWorld(Player player) {
        try {
            world.send(player);
            player.sendMessage(Placeholders.message(text().left()));
        } catch (RuntimeException | LinkageError failure) {
            RookLogger.LOG.error("Failed to return {} from a replay", player.getName(), failure);
            kick(player);
        }
    }

    ReplayDenial noResponse() {
        return ReplayDenial.of(RookReplayFailure.NO_RESPONSE, text().noResponse());
    }

    void end(Player player) {
        viewerProtection.end(player);
    }

    private void start(
            Watcher watcher,
            RookUser user,
            ViewedReplay replay,
            PaperReplay entered,
            EntryListener listener,
            Runnable ended) {
        Player player = watcher.player();
        viewerProtection.start(player);
        ViewerServer server = new WatchSession(
                this,
                watcher,
                entered,
                screens.of(player, replay),
                entry -> reached(user, watcher, replay, entered, entry),
                listener,
                () -> {
                    if (replay.hosted()) {
                        hosted.remove(replay.shared());
                    }
                    events.left(user, entered);
                    ended.run();
                });
        ReplayViewer viewer = viewers.enter(
                watcher.checked(),
                new ReplayRequest(replay.replay(), exemption(), screens.hotbar(replay.hosted()), server));
        player.getScheduler().runDelayed(rook.plugin(), _ -> viewer.stopEntering(), null, MAX_ENTRY_TICKS);
    }

    private void reached(
            RookUser user, Watcher watcher, ViewedReplay replay, PaperReplay entered, RecordedAlert.Entry entry) {
        if (replay.showsFlagsTo(watcher.player())) {
            events.reached(user, entered, entry);
        }
    }

    private Exemption exemption() {
        return new Exemption(
                new PluginRequester(rook.plugin()),
                REASON,
                null,
                ExemptionScope.EVERY_CHECK,
                EnumSet.allOf(Exempt.class));
    }

    // Rook stops before it could send them their world again
    private void kickAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (viewerProtection.covers(player)) {
                viewerProtection.end(player);
                kick(player);
            }
        }
    }

    private void kick(Player player) {
        player.kick(Placeholders.message(text().kick()));
    }

    private ReplayText text() {
        return rook.config().current().messages().command().replay();
    }
}
