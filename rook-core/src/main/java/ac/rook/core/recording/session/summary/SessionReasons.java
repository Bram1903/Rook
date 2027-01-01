/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.summary;

import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.SaveReason;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

public final class SessionReasons {

    public static final long NEVER = Long.MIN_VALUE;

    @Getter
    private volatile @Nullable RecordingRequest requested;

    private volatile @Nullable PluginSave pluginSave;

    private volatile boolean flagged;
    private volatile boolean mitigated;
    private volatile boolean punished;
    private volatile boolean disconnected;
    private volatile boolean noted;

    @Getter
    private volatile boolean discarded;

    @Getter
    @Setter
    private volatile boolean cutShort;

    @Getter
    private volatile long lastDetectionNanos = NEVER;

    public void request(@Nullable RecordingRequest request) {
        requested = request;
    }

    public void discard() {
        requested = null;
        discarded = true;
    }

    public boolean manual() {
        return requested != null;
    }

    public boolean mitigates() {
        RecordingRequest request = requested;
        return request == null || request.mitigate();
    }

    public RecordingLabel label() {
        RecordingRequest request = requested;
        return request != null ? request.label() : RecordingLabel.UNKNOWN;
    }

    public void update(String event, long nanos) {
        switch (event) {
            case "disconnect" -> disconnected = true;
            case "flag" -> {
                flagged = true;
                lastDetectionNanos = nanos;
            }
            case "mitigate", "drop", "stopped" -> {
                mitigated = true;
                lastDetectionNanos = nanos;
            }
            case "punish", "punished", "external-punishment" -> {
                punished = true;
                lastDetectionNanos = nanos;
            }
            default -> {}
        }
    }

    public void note() {
        noted = true;
    }

    public void save(PluginSave save) {
        pluginSave = save;
    }

    public SequencedMap<String, String> entries() {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        RecordingRequest request = requested;
        if (request != null) {
            entries.put(SessionEntries.STARTED_BY, request.startedBy());
        }
        PluginSave save = pluginSave;
        if (save != null) {
            entries.putAll(save.entries());
        }
        return entries;
    }

    public boolean hasDetection() {
        return lastDetectionNanos != NEVER;
    }

    public @Nullable SaveReason saveReason(List<SaveReason> saveReasons) {
        if (discarded) {
            return null;
        }
        for (SaveReason reason : saveReasons) {
            if (has(reason)) {
                return reason;
            }
        }
        // what comes after it, a punishment too, is on no recording
        if (cutShort && flagged && !saveReasons.isEmpty()) {
            return SaveReason.FLAGGED;
        }
        return pluginSave != null ? SaveReason.PLUGIN : null;
    }

    private boolean has(SaveReason reason) {
        return switch (reason) {
            case PUNISHED -> punished;
            case DISCONNECTED -> disconnected;
            case FLAGGED -> flagged;
            case MITIGATED -> mitigated;
            case NOTED -> noted;
            case LABELLED -> label() != RecordingLabel.UNKNOWN;
            case ALWAYS -> true;
            case PLUGIN -> pluginSave != null;
        };
    }
}
