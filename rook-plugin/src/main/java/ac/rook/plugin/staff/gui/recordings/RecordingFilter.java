/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.recordings;

import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingKind;

import java.util.List;
import java.util.Optional;

// empty for every kind, and for every reason
record RecordingFilter(Optional<RecordingKind> kind, Optional<String> reason) {

    static final RecordingFilter ALL = new RecordingFilter(Optional.empty(), Optional.empty());

    List<RecordingDetails> shown(List<RecordingDetails> recordings) {
        return recordings.stream()
                .filter(recording ->
                        kind.isEmpty() || kind.get() == recording.id().kind())
                .filter(recording ->
                        reason.isEmpty() || reason.get().equals(recording.name().word()))
                .toList();
    }

    RecordingFilter nextKind() {
        Optional<RecordingKind> next = kind.isEmpty()
                ? Optional.of(RecordingKind.MANUAL)
                : kind.filter(RecordingKind.MANUAL::equals).map(_ -> RecordingKind.AUTOMATIC);
        return new RecordingFilter(next, reason);
    }

    // through the reasons the recordings have
    RecordingFilter nextReason(List<RecordingDetails> recordings) {
        List<String> reasons = reasons(recordings);
        int next = reasonIndex(reasons) + 1;
        return new RecordingFilter(kind, next < reasons.size() ? Optional.of(reasons.get(next)) : Optional.empty());
    }

    // -1 where it shows every reason
    int reasonIndex(List<String> reasons) {
        return reason.map(reasons::indexOf).orElse(-1);
    }

    static List<String> reasons(List<RecordingDetails> recordings) {
        return recordings.stream()
                .map(recording -> recording.name().word())
                .distinct()
                .sorted()
                .toList();
    }
}
