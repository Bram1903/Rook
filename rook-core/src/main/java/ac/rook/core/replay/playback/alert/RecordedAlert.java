/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.alert;

import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.mitigation.Mitigation;
import ac.rook.core.recording.PluginEntry;
import ac.rook.core.recording.chat.ChatLine;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

// what Rook did to the recorded player, at nanoseconds from the start of the recording
public sealed interface RecordedAlert {

    long nanos();

    record Flags(
            long nanos,
            String source,
            String check,
            int level,
            int count,
            String reason,
            String details,
            Map<String, String> data,
            Set<Mitigation> mitigations)
            implements RecordedAlert {

        Flags flaggedAgain(Flags last) {
            return new Flags(
                    nanos,
                    source,
                    check,
                    last.level,
                    count + last.count,
                    last.reason,
                    last.details,
                    last.data,
                    mitigations);
        }

        Flags mitigated(Mitigation mitigation) {
            Set<Mitigation> all = EnumSet.of(mitigation);
            all.addAll(mitigations);
            return new Flags(nanos, source, check, level, count, reason, details, data, all);
        }
    }

    record Entry(long nanos, PluginEntry entry) implements RecordedAlert {}

    record Chat(long nanos, ChatLine line) implements RecordedAlert {}

    record Punishment(long nanos, PunishmentType type, String run) implements RecordedAlert {}

    sealed interface Mitigated extends RecordedAlert {

        int count();
    }

    record Stopped(long nanos, Cancellation cancellation, int count) implements Mitigated {

        Stopped again(Stopped last) {
            return new Stopped(nanos, cancellation, count + last.count);
        }
    }

    // the furthest one of them moved the player, and 0 for a vehicle, whose place only the server has
    record Setback(long nanos, boolean vehicle, double blocks, int count) implements Mitigated {

        Setback again(Setback last) {
            return new Setback(nanos, vehicle, Math.max(blocks, last.blocks), count + last.count);
        }
    }
}
