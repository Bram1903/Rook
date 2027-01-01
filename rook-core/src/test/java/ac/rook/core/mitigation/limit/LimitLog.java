/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.mitigation.MitigationListener;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.mitigation.recorded.cancel.CancelledPacket;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.recording.CancelledAction;
import ac.rook.core.recording.Recording;
import ac.rook.core.recording.event.EventType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// what the limits raised, alerted and recorded, with another plugin that cancels them when the test says
public final class LimitLog implements MitigationListener, Recording {

    private final List<String> events = new ArrayList<>();
    private final List<String> alerted = new ArrayList<>();
    private final List<String> recorded = new ArrayList<>();
    private final List<CancelReason> reasons = new ArrayList<>();
    private int resumed;
    private boolean cancels;
    private boolean punishes = true;

    public LimitLog cancels() {
        cancels = true;
        return this;
    }

    public LimitLog holdsPunishmentsBack() {
        punishes = false;
        return this;
    }

    @Override
    public boolean punishes() {
        return punishes;
    }

    public List<String> events() {
        return events;
    }

    public List<String> alerted() {
        return alerted;
    }

    public int resumed() {
        return resumed;
    }

    public List<CancelReason> reasons() {
        return reasons;
    }

    public List<String> recorded() {
        return recorded;
    }

    @Override
    public Optional<String> cancelledBy(RookPlayer player, AppliedLimit applied) {
        events.add(words(applied));
        return cancels ? Optional.of("Staff") : Optional.empty();
    }

    @Override
    public void limited(RookPlayer player, AppliedLimit applied) {
        alerted.add(words(applied));
    }

    @Override
    public void resumed(RookPlayer player) {
        resumed++;
    }

    @Override
    public void serverTickStart(long nanos) {}

    @Override
    public void serverTickEnd(long nanos) {}

    @Override
    public <E> void event(EventType<E> type, E event, long nanos) {
        if (event instanceof CancelledPacket cancelled) {
            reasons.add(cancelled.reason());
        } else if (event instanceof ReachedLimit reached) {
            recorded.add((reached.limit().key() + " " + reached.details()).strip());
        } else if (event instanceof CancelledAction cancelled) {
            recorded.add(cancelled.subject() + " " + cancelled.details() + ", cancelled by " + cancelled.plugin());
        }
    }

    @Override
    public void note(String key, String value, long nanos) {}

    private static String words(AppliedLimit applied) {
        return applied.limit() + " " + applied.action() + " " + applied.detail();
    }
}
