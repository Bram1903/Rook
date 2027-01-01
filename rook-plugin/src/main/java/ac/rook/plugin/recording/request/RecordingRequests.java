/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.request;

import ac.rook.api.recording.RookRecordingStatus;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.command.record.RecordText;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.session.RecordingSession;
import ac.rook.core.recording.session.Recordings;
import ac.rook.plugin.recording.RecordingService;
import ac.rook.plugin.recording.open.OpenRecordings;
import ac.rook.plugin.text.Placeholders;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.user.ProtocolUser;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

// what /rook record and the GUI do
public final class RecordingRequests {

    private final Plugin plugin;
    private final RecordingService service;
    private final Recordings recordings;
    private final ConfigHolder config;

    public RecordingRequests(Plugin plugin, RecordingService service, ConfigHolder config) {
        this.plugin = plugin;
        this.service = service;
        this.recordings = service.recordings();
        this.config = config;
    }

    // kicks a player who is online, so the recording has a whole session
    public void start(
            RecordingRequester by, String player, Optional<Player> online, RecordingLabel label, boolean mitigate) {
        recordings.waiting().start(player, new RecordingRequest(label, by.senderName(), mitigate), by.nanos());
        online.ifPresent(kicked -> {
            Component kick = Placeholders.message(text().kick(), "player", player);
            kicked.getScheduler().run(plugin, _ -> kicked.kick(kick), null);
        });
        Message started = mitigate ? text().startedMitigated() : text().started();
        by.reply(started, "player", player, "label", label.word());
    }

    public void shadow(RecordingRequester by, Player player) {
        String name = player.getName();
        RecordingRequest request = new RecordingRequest(RecordingLabel.UNKNOWN, by.senderName());
        long nanos = by.nanos();
        ProtocolUser user = PaperProtocol.user(player);
        if (user == null) {
            recordings.waiting().shadow(player.getUniqueId(), name, request);
            by.reply(text().shadowed(), "player", name);
            return;
        }
        recordings.execute(user, session -> {
            switch (service.request(session, request, nanos)) {
                case RUNNING ->
                    by.reply(
                            text().running(),
                            "player",
                            name,
                            "label",
                            session.reasons().label().word());
                case PROMOTED -> by.reply(text().promoted(), "player", name);
                case WAITING -> by.reply(text().shadowed(), "player", name);
                case CANCELLED -> by.fail(text().cancelled(), "player", name);
            }
        });
    }

    public void stop(RecordingRequester by, String player, Optional<Player> online) {
        Optional<ProtocolUser> user = online.map(PaperProtocol::user);
        if (user.isEmpty()) {
            by.fail(text().notRecording(), "player", player);
            return;
        }
        RecordingRequest request = new RecordingRequest(RecordingLabel.UNKNOWN, by.senderName());
        long nanos = by.nanos();
        recordings.execute(user.get(), session -> {
            ClosedRecording closed = recordings.stop(session, request, nanos);
            if (closed == null) {
                by.reply(text().notRecording(), "player", player);
            } else {
                String file = OpenRecordings.saved(closed)
                        .map(saved -> saved.name().file())
                        .orElse("");
                by.reply(text().stopped(), "player", player, "file", file);
            }
        });
    }

    public void cancel(RecordingRequester by, String player, Optional<Player> online) {
        WaitingRecordings waiting = recordings.waiting();
        boolean dropped = waiting.cancel(player);
        dropped |=
                online.map(shadow -> waiting.cancelShadow(shadow.getUniqueId())).orElse(false);
        if (dropped) {
            by.reply(text().dropped(), "player", player);
        } else {
            by.fail(text().notWaiting(), "player", player);
        }
    }

    public void note(RecordingRequester by, Player player, String note) {
        String name = player.getName();
        ProtocolUser user = PaperProtocol.user(player);
        if (user == null) {
            by.fail(text().notRecording(), "player", name);
            return;
        }
        long nanos = by.nanos();
        recordings.execute(user, session -> {
            boolean noted = recordings.note(session, by.senderName(), note, nanos);
            by.reply(noted ? text().noted() : text().notRecording(), "player", name);
        });
    }

    // safe on any thread
    public RecordStatus status(String player, long nanos) {
        for (RecordingSession session : recordings.open()) {
            if (session.user().name().equalsIgnoreCase(player)) {
                boolean manual = session.reasons().manual();
                return new RecordStatus(
                        manual ? RookRecordingStatus.REQUESTED : RookRecordingStatus.AUTOMATIC,
                        session.reasons().label());
            }
        }
        return waiting(player, nanos)
                .map(waiting -> new RecordStatus(
                        RookRecordingStatus.WAITING, waiting.request().label()))
                .orElse(new RecordStatus(RookRecordingStatus.NOT_RECORDED, RecordingLabel.UNKNOWN));
    }

    private Optional<WaitingRecordings.Waiting> waiting(String player, long nanos) {
        return Optional.ofNullable(recordings.waiting().waitingFor(player, nanos))
                .or(() -> recordings.waiting().shadows().stream()
                        .filter(shadow -> shadow.name().equalsIgnoreCase(player))
                        .findFirst());
    }

    private RecordText text() {
        return config.current().messages().command().record();
    }
}
