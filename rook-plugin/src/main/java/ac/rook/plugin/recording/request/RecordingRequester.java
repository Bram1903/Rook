/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.request;

import ac.rook.core.config.message.Message;

// who starts a recording, by a command or in the GUI
public interface RecordingRequester {

    String senderName();

    long nanos();

    // on any thread
    void reply(Message message, String... placeholders);

    void fail(Message message, String... placeholders);
}
