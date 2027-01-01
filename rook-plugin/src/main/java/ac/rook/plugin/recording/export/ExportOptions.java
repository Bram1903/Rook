/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

// whether the copy goes to an upload service too, and whether it keeps what was written in the chat
public record ExportOptions(boolean upload, boolean chat) {}
