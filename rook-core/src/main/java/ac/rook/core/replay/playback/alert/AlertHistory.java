/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.alert;

import ac.rook.core.check.punishment.ExecutedPunishment;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.check.violation.Violation;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.mitigation.recorded.StartedMitigation;
import ac.rook.core.mitigation.recorded.StartedSetback;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.mitigation.recorded.cancel.CancelledPacket;
import ac.rook.core.mitigation.recorded.cancel.StoppedAction;
import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.chat.ChatLine;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.file.batch.BatchMark;
import ac.rook.core.replay.recording.RecordingSource;
import ac.rook.core.replay.recording.entry.RecordedEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.BinaryOperator;

// combines the flags of a check and what was stopped within a second, as live alerts do
final class AlertHistory {

    private static final long COMBINED_NANOS = TimeUnit.SECONDS.toNanos(1);
    private static final Set<BatchMark> MARKS = EnumSet.of(
            BatchMark.FLAG,
            BatchMark.MITIGATION,
            BatchMark.STOPPED,
            BatchMark.PUNISHMENT,
            BatchMark.PLUGIN,
            BatchMark.CHAT);

    private final long startNanos;
    private final List<RecordedAlert> alerts = new ArrayList<>();
    private final Map<Object, Integer> lastIndex = new HashMap<>();

    private AlertHistory(long startNanos) {
        this.startNanos = startNanos;
    }

    static List<RecordedAlert> read(RecordingSource source) throws IOException {
        AlertHistory history = new AlertHistory(source.info().startNanos());
        source.events(MARKS, history::onEvent);
        return List.copyOf(history.alerts);
    }

    private void onEvent(RecordedEvent event) {
        EventFields fields = event.fields();
        long nanos = event.nanos() - startNanos;
        if (event.is(Violation.FLAG)) {
            flag(nanos, fields);
        } else if (event.is(StartedMitigation.TYPE)) {
            mitigation(fields.text("check"), fields.text("step"));
        } else if (event.is(ExecutedPunishment.TYPE)) {
            punishment(nanos, fields.text("type"), fields.text("run"));
        } else if (event.is(CancelledPacket.TYPE)) {
            cancelled(nanos, fields.text("packet"), new CancelReason(fields.text("cause"), fields.text("by")));
        } else if (event.is(StoppedAction.TYPE)) {
            stopped(nanos, new Cancellation.Action(fields.text("type"), fields.text("event")));
        } else if (event.is(StartedSetback.TYPE)) {
            setback(nanos, fields.bool("vehicle"), fields.decimal("moved"));
        } else if (event.is(ChatLine.TYPE)) {
            constant(ChatLine.Kind.class, fields.text("kind")).ifPresent(kind -> chat(nanos, kind, fields));
        } else if (event.is(PluginEntry.TYPE)) {
            constant(PluginEntry.Type.class, fields.text("type")).ifPresent(type -> entry(nanos, type, fields));
        }
    }

    private void flag(long nanos, EventFields fields) {
        String check = fields.text("check");
        int level = (int) fields.number("level");
        combine(
                check,
                new RecordedAlert.Flags(
                        nanos, "", check, level, 1, fields.text("reason"), fields.text("details"), Map.of(), Set.of()),
                RecordedAlert.Flags.class,
                RecordedAlert.Flags::flaggedAgain);
    }

    private void chat(long nanos, ChatLine.Kind kind, EventFields fields) {
        ChatLine line = new ChatLine(kind, fields.text("sender"), fields.text(ChatLine.MESSAGE));
        alerts.add(new RecordedAlert.Chat(nanos, line));
    }

    private void entry(long nanos, PluginEntry.Type type, EventFields fields) {
        PluginEntry entry = new PluginEntry(
                fields.text("plugin"),
                type,
                fields.text("source"),
                fields.text("name"),
                fields.text("details"),
                Math.max(1, (int) fields.number("level")),
                fields.entries("data"));
        if (entry.name().isBlank()) {
            return;
        }
        alerts.add(new RecordedAlert.Entry(nanos, entry));
        if (type == PluginEntry.Type.FLAG) {
            combine(
                    List.of(PluginEntry.TYPE, entry.source(), entry.name()),
                    new RecordedAlert.Flags(
                            nanos,
                            entry.source(),
                            entry.name(),
                            entry.level(),
                            1,
                            "",
                            entry.details(),
                            entry.data(),
                            Set.of()),
                    RecordedAlert.Flags.class,
                    RecordedAlert.Flags::flaggedAgain);
        }
    }

    private void mitigation(String check, String step) {
        Optional<Mitigation> mitigation = constant(Mitigation.class, step);
        mitigation.ifPresent(started ->
                last(check, RecordedAlert.Flags.class).ifPresent(flags -> replace(check, flags.mitigated(started))));
    }

    private void punishment(long nanos, String type, String run) {
        constant(PunishmentType.class, type)
                .ifPresent(found -> alerts.add(new RecordedAlert.Punishment(nanos, found, run)));
    }

    // a setback cancels every movement until the client is back, which is no alert of its own
    private void cancelled(long nanos, String packet, CancelReason reason) {
        if (!reason.equals(CancelReason.SETBACK)) {
            stopped(nanos, new Cancellation.Packet(packet, reason));
        }
    }

    private void stopped(long nanos, Cancellation cancellation) {
        combine(
                cancellation,
                new RecordedAlert.Stopped(nanos, cancellation, 1),
                RecordedAlert.Stopped.class,
                RecordedAlert.Stopped::again);
    }

    private void setback(long nanos, boolean vehicle, double blocks) {
        combine(
                List.of(StartedSetback.TYPE, vehicle),
                new RecordedAlert.Setback(nanos, vehicle, blocks, 1),
                RecordedAlert.Setback.class,
                RecordedAlert.Setback::again);
    }

    private <A extends RecordedAlert> void combine(Object key, A alert, Class<A> type, BinaryOperator<A> joined) {
        Optional<A> before = last(key, type).filter(last -> alert.nanos() - last.nanos() < COMBINED_NANOS);
        if (before.isPresent()) {
            replace(key, joined.apply(before.get(), alert));
        } else {
            lastIndex.put(key, alerts.size());
            alerts.add(alert);
        }
    }

    private <A extends RecordedAlert> Optional<A> last(Object key, Class<A> type) {
        return Optional.ofNullable(lastIndex.get(key)).map(alerts::get).map(type::cast);
    }

    private void replace(Object key, RecordedAlert alert) {
        alerts.set(lastIndex.get(key), alert);
    }

    // empty for a name only another build of Rook has
    private static <E extends Enum<E>> Optional<E> constant(Class<E> type, String name) {
        return EnumSet.allOf(type).stream()
                .filter(each -> each.name().equals(name))
                .findFirst();
    }
}
