/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.config;

import ac.rook.core.config.message.Message;
import ac.rook.core.config.section.ConfigSection;

public record RecordingPostConfig(PostConfig post, Message withoutFile, boolean deleteAfterSending) {

    private static final Message WITHOUT_FILE = Message.of(
            "-# The file is too large for Discord (<rk_size>). You can find it on <rk_server> as <rk_file>.",
            PostConfig.RECORDINGS.title().placeholders());

    static RecordingPostConfig read(ConfigSection recordings) {
        return new RecordingPostConfig(
                PostConfig.read(recordings, PostConfig.RECORDINGS),
                WITHOUT_FILE.read(recordings, "without-file"),
                recordings.bool("delete-after-sending", true));
    }
}
