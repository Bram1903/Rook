/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.replay;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.RookReplayFailure;
import ac.rook.api.replay.RookReplays;
import ac.rook.api.user.RookUser;
import ac.rook.core.RookLogger;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.replay.Replays;
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.runtime.Services;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public final class PaperRookReplays implements RookReplays {

    private static final Duration MAX_FROM = Duration.ofDays(1); // longer than any recording

    private final Services rook;
    private final Replays replays;

    public PaperRookReplays(Services rook, Replays replays) {
        this.rook = rook;
        this.replays = replays;
    }

    @Override
    public List<RookReplay> active() {
        return replays.active();
    }

    @Override
    public CompletableFuture<RookReplay> start(Plugin plugin, RookUser user, String recordingId, Duration from) {
        Objects.requireNonNull(recordingId);
        if (from.isNegative()) {
            throw new IllegalArgumentException("The time must not be negative: " + from);
        }
        Duration start = from.compareTo(MAX_FROM) < 0 ? from : MAX_FROM;
        RookLogger.LOG.info("{} started a replay of {} for {}", plugin.getName(), recordingId, user.name());
        return enter(plugin, user, (watcher, entry) -> {
            if (RecordingName.of(recordingId).isPresent()) {
                replays.watch(watcher, recordingId, start, entry);
            } else {
                entry.failed(notFound(recordingId)); // the command takes the name of a player too
            }
        });
    }

    @Override
    public CompletableFuture<RookReplay> join(Plugin plugin, RookUser user, RookReplay replay) {
        Objects.requireNonNull(replay);
        return enter(plugin, user, (watcher, entry) -> replays.guests().join(watcher, replay, entry));
    }

    private ReplayDenial notFound(String recordingId) {
        ReplayText text = rook.config().current().messages().command().replay();
        return ReplayDenial.of(RookReplayFailure.RECORDING_NOT_FOUND, text.noRecording(), "file", recordingId);
    }

    private CompletableFuture<RookReplay> enter(
            Plugin plugin, RookUser user, BiConsumer<Watcher, EntryListener> enter) {
        Registrations.requireEnabled(plugin);
        RookPlayer checked = PaperRookUsers.access(user).player();
        Player player = rook.plugin().getServer().getPlayer(user.uuid());
        if (player == null || checked.disconnected()) {
            return CompletableFuture.failedFuture(EntryFuture.left());
        }
        Watcher watcher = new Watcher(player, checked);
        EntryFuture entry = new EntryFuture(rook.plugin(), watcher);
        watcher.run(rook.plugin(), () -> enter.accept(watcher, entry), entry::ended);
        return entry.result();
    }
}
