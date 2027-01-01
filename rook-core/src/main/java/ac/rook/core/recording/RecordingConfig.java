/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording;

import ac.rook.core.config.section.ConfigSection;
import ac.rook.core.recording.save.SaveReason;

import java.util.ArrayList;
import java.util.List;

public record RecordingConfig(
        boolean everyone,
        boolean chat,
        List<SaveReason> saveReasons,
        int deleteAfterDays,
        int maxMebibytes,
        int maxOpenMebibytes,
        int maxReplays) {

    public static final RecordingConfig DEFAULT =
            new RecordingConfig(true, true, List.of(SaveReason.PUNISHED, SaveReason.LABELLED), 14, 4096, 8192, 8);

    public RecordingConfig {
        saveReasons = List.copyOf(saveReasons);
    }

    public static RecordingConfig read(ConfigSection recordings, RecordingConfig defaults) {
        return new RecordingConfig(
                recordings.bool("everyone", defaults.everyone()),
                recordings.bool("chat", defaults.chat()),
                saveReasons(recordings, defaults.saveReasons()),
                recordings.number("delete-after-days", defaults.deleteAfterDays()),
                recordings.number("max-size-mb", defaults.maxMebibytes()),
                recordings.number("max-open-size-mb", defaults.maxOpenMebibytes()),
                recordings.number("max-replays", defaults.maxReplays()));
    }

    private static List<SaveReason> saveReasons(ConfigSection recordings, List<SaveReason> defaults) {
        List<String> defaultWords = new ArrayList<>(defaults.size());
        defaults.forEach(reason -> defaultWords.add(reason.word()));
        List<SaveReason> reasons = new ArrayList<>();
        for (String word : recordings.list("save", "reasons", defaultWords)) {
            SaveReason reason = SaveReason.of(word);
            if (reason == null || reason == SaveReason.PLUGIN) {
                recordings.report("save", "unknown reason " + word);
            } else if (!reasons.contains(reason)) {
                reasons.add(reason);
            }
        }
        return reasons;
    }
}
