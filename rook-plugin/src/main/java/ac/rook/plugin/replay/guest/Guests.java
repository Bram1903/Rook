/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.guest;

import ac.rook.api.replay.RookReplay;
import ac.rook.api.replay.RookReplayFailure;
import ac.rook.core.RookLogger;
import ac.rook.core.config.message.command.replay.ReplayText;
import ac.rook.core.replay.scene.join.SceneJoin;
import ac.rook.plugin.replay.entry.EntryListener;
import ac.rook.plugin.replay.entry.EntryMessages;
import ac.rook.plugin.replay.entry.ReplayDenial;
import ac.rook.plugin.replay.entry.ReplayEntry;
import ac.rook.plugin.replay.entry.Watcher;
import ac.rook.plugin.replay.file.OpenedReplay;
import ac.rook.plugin.replay.file.ViewedReplay;
import ac.rook.plugin.replay.session.WatchSessions;
import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.text.Placeholders;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

// the players who accepted an invite, by the same rules as one who opens a recording
public final class Guests {

    private final Services rook;
    private final ReplayEntry entry;
    private final WatchSessions sessions;
    private final HostedReplays hosted;

    public Guests(Services rook, ReplayEntry entry, WatchSessions sessions, HostedReplays hosted) {
        this.rook = rook;
        this.entry = entry;
        this.sessions = sessions;
        this.hosted = hosted;
    }

    public boolean invited(Player player) {
        return hosted.invites().stored(player.getUniqueId());
    }

    // on the guest's thread
    public void join(Player guest, String hostName) {
        Player host = rook.plugin().getServer().getPlayerExact(hostName);
        Optional<Watcher> watcher = entry.watcher(guest);
        if (host == null || watcher.isEmpty() || !hosted.invites().open(host.getUniqueId(), guest.getUniqueId())) {
            guest.sendMessage(over());
            return;
        }
        hosted.of(host.getUniqueId())
                .ifPresentOrElse(
                        replay -> join(watcher.get(), host, replay, new EntryMessages(guest)),
                        () -> guest.sendMessage(over()));
    }

    // on the guest's thread, for a plugin that lets them watch without an invite
    public void join(Watcher guest, RookReplay replay, EntryListener listener) {
        UUID hostId = replay.host().uuid();
        Player host = rook.plugin().getServer().getPlayer(hostId);
        Optional<OpenedReplay.Ready> running = hosted.of(hostId).filter(ready -> sessions.runs(ready.replay(), replay));
        if (host == null || running.isEmpty()) {
            listener.failed(ended());
            return;
        }
        join(guest, host, running.get(), listener);
    }

    private void join(Watcher guest, Player host, OpenedReplay.Ready replay, EntryListener listener) {
        Optional<ReplayDenial> denial = entry.join(guest);
        if (denial.isPresent()) {
            listener.failed(denial.get());
            return;
        }
        try {
            show(guest, host, replay, listener);
        } catch (RuntimeException failure) {
            fail(guest, denial(failure), listener);
        }
    }

    private void show(Watcher guest, Player host, OpenedReplay.Ready replay, EntryListener listener) {
        Optional<SceneJoin> join = replay.joinOf(guest.user());
        if (join.isEmpty()) {
            fail(
                    guest,
                    ReplayDenial.of(
                            RookReplayFailure.UNSUPPORTED_CLIENT, text().otherRelease(), "recorded", replay.release()),
                    listener);
            return;
        }
        replay.replay().join(join.get(), guest.user()).whenComplete((shown, failure) -> {
            if (failure != null) {
                fail(guest, denial(failure), listener);
            } else if (shown.isEmpty()) {
                fail(guest, ReplayDenial.of(RookReplayFailure.OTHER_DATA_PACKS, text().otherDataPacks()), listener);
            } else {
                ViewedReplay viewed = replay.forGuest(shown.get());
                guest.run(rook.plugin(), () -> enter(guest, host, replay, viewed, listener), () -> {
                    leave(guest, viewed);
                    listener.ended();
                });
            }
        });
    }

    private void fail(Watcher guest, ReplayDenial denial, EntryListener listener) {
        entry.end(guest);
        listener.failed(denial);
    }

    private void enter(
            Watcher guest, Player host, OpenedReplay.Ready hosts, ViewedReplay replay, EntryListener listener) {
        UUID uuid = guest.player().getUniqueId();
        hosted.join(uuid, host.getUniqueId());
        Optional<ReplayDenial> denial = entry.denial(guest)
                .or(() -> sessions.enter(guest, replay, listener, () -> returned(guest, hosts, replay, listener)));
        if (denial.isPresent()) {
            leave(guest, replay);
            listener.failed(denial.get());
            return;
        }
        hosted.invites().end(host.getUniqueId(), uuid);
        host.sendMessage(Placeholders.message(
                text().invite().joined(), "player", guest.player().getName()));
    }

    // on any thread
    private void returned(Watcher guest, OpenedReplay.Ready hosts, ViewedReplay replay, EntryListener listener) {
        leave(guest, replay);
        if (hosts.replay().stopped()) {
            guest.player().sendMessage(Placeholders.message(text().invite().ended()));
        }
        listener.ended();
    }

    // on any thread
    private void leave(Watcher guest, ViewedReplay replay) {
        replay.replay().stop();
        hosted.leave(guest.player().getUniqueId());
        entry.end(guest);
    }

    // nobody can join a replay that ended
    private ReplayDenial denial(Throwable failure) {
        if (failure instanceof TimeoutException) {
            return ended();
        }
        RookLogger.LOG.warn("Failed to let a guest join a replay", failure);
        return ReplayDenial.of(RookReplayFailure.RECORDING_NOT_READABLE, text().failed(), "cause", failure.toString());
    }

    private ReplayDenial ended() {
        return ReplayDenial.of(RookReplayFailure.REPLAY_ENDED, text().invite().ended());
    }

    private Component over() {
        return Placeholders.message(text().invite().over());
    }

    private ReplayText text() {
        return rook.config().current().messages().command().replay();
    }
}
