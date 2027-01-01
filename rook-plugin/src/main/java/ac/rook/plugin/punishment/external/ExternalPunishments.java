/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.api.user.RookUser;
import ac.rook.core.recording.Recording;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.punishment.event.PaperExternalPunishmentEvent;
import ac.rook.plugin.api.user.PaperRookUsers;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public final class ExternalPunishments {

    private static final Pattern CONTROL = Pattern.compile("\\p{Cntrl}+");
    private static final int MAX_LENGTH = 200;

    private final PaperRookUsers users;
    private final EventListeners<PaperExternalPunishmentEvent> events;
    private final RookCommands rookCommands;
    private final RecentPlayers removed;

    public ExternalPunishments(
            PaperRookUsers users, PaperRookEvents events, RookCommands rookCommands, RecentPlayers removed) {
        this.users = users;
        this.events = events.listeners(PaperExternalPunishmentEvent.class);
        this.rookCommands = rookCommands;
        this.removed = removed;
    }

    // on any thread. Does nothing for a player Rook does not check
    public void add(UUID player, ExternalPunishment punishment) {
        Optional<RookUser> user = users.byUuid(player);
        if (user.isEmpty() || rookCommands.caused(player, punishment) || afterRemoval(player, punishment)) {
            return;
        }
        if (punishment.removesPlayer()) {
            removed.add(player);
        }
        PaperRookUsers.access(user.get()).change((tracked, nanos) -> {
            record(tracked.recording(), punishment, nanos);
            if (!events.empty()) {
                events.call(new PaperExternalPunishmentEvent(user.get(), punishment));
            }
        });
    }

    // a ban plugin kicks the player right after its ban or kick
    private boolean afterRemoval(UUID player, ExternalPunishment punishment) {
        return punishment.type() == RookPunishmentType.KICK && removed.has(player);
    }

    private static void record(Recording recording, ExternalPunishment punishment, long nanos) {
        String type = punishment.type().name();
        String written = CONTROL.matcher(punishment.words()).replaceAll(" ");
        String words = written.substring(0, Math.min(written.length(), MAX_LENGTH));
        if (punishment.removesPlayer()) {
            recording.event(RecordedPunishment.TYPE, new RecordedPunishment(type, words), nanos);
        } else {
            recording.note(RecordedPunishment.TYPE.name(), type + " " + words, nanos);
        }
    }
}
