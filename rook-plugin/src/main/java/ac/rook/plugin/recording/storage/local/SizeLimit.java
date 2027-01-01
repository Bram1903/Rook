/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.storage.local;

import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.text.FileSize;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

// which automatic recordings go once they are too large together
final class SizeLimit {

    static final long PLAYER_BYTES = 100 * FileSize.MEBIBYTE;

    private final List<Sized> recordings = new ArrayList<>();

    synchronized void add(RecordingId recording, long bytes) {
        recordings.add(new Sized(recording, bytes));
    }

    // after one was saved, which its webhook still sends
    synchronized List<RecordingId> removeOverLimits(RecordingId saved, long maxBytes, Predicate<RecordingId> exists) {
        Removal removal = new Removal(recording -> !recording.equals(saved), exists);
        removal.ofPlayer(saved.player());
        removal.ofAll(maxBytes);
        return removal.removed;
    }

    synchronized List<RecordingId> removeOverLimit(long maxBytes, Predicate<RecordingId> exists) {
        Removal removal = new Removal(_ -> true, exists);
        removal.ofAll(maxBytes);
        return removal.removed;
    }

    private final class Removal {

        private final Predicate<RecordingId> removable;
        private final Predicate<RecordingId> exists;
        private final List<RecordingId> removed = new ArrayList<>();

        private Removal(Predicate<RecordingId> removable, Predicate<RecordingId> exists) {
            this.removable = removable;
            this.exists = exists;
        }

        // the largest first, or a player removes what they were recorded for by filling another recording. A saved one
        // that is too large goes with the next, and no smaller one in its place
        private void ofPlayer(UUID player) {
            List<Sized> ofPlayer = new ArrayList<>(recordings);
            ofPlayer.removeIf(each -> !each.recording().player().equals(player));
            long total = present(ofPlayer, PLAYER_BYTES);
            ofPlayer.sort(Comparator.comparingLong(Sized::bytes).reversed());
            for (Sized each : ofPlayer) {
                if (total <= PLAYER_BYTES) {
                    return;
                }
                total -= each.bytes();
                if (removable.test(each.recording())) {
                    remove(each);
                }
            }
        }

        // the oldest first and those of a punishment last, or players Rook only disconnects remove what another was
        // punished for
        private void ofAll(long maxBytes) {
            List<Sized> all = new ArrayList<>(recordings);
            long total = present(all, maxBytes);
            if (total <= maxBytes) {
                return;
            }
            all.sort(Comparator.comparing((Sized each) -> each.recording().evidence())
                    .thenComparing(each -> each.recording().name().text()));
            for (Sized each : all) {
                if (total <= maxBytes) {
                    return;
                }
                if (removable.test(each.recording())) {
                    total -= each.bytes();
                    remove(each);
                }
            }
        }

        // the bytes of those that are still there, which is only looked at where they are too large
        private long present(List<Sized> each, long maxBytes) {
            if (total(each) > maxBytes) {
                each.removeIf(one -> !exists.test(one.recording()) && recordings.remove(one));
            }
            return total(each);
        }

        private void remove(Sized each) {
            recordings.remove(each);
            removed.add(each.recording());
        }

        private static long total(List<Sized> each) {
            long total = 0;
            for (Sized one : each) {
                total += one.bytes();
            }
            return total;
        }
    }

    private record Sized(RecordingId recording, long bytes) {}
}
