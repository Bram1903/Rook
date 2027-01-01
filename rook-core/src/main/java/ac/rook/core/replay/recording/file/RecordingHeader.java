/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.recording.file;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.replay.recording.RecordedReleases;
import ac.rook.core.replay.recording.RecordingInfo;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

record RecordingHeader(FileRecord.Header header) {

    RecordingInfo info() throws IOException {
        String leftOut = header.entries().get("recording.left-out-server");
        if (leftOut != null) {
            throw new IOException("The recording left out " + leftOut + " packets of the server before play");
        }
        return new RecordingInfo(
                entry("player.name"), UUID.fromString(entry("player.uuid")), releases(), header.nanos());
    }

    private RecordedReleases releases() throws IOException {
        String protocol = entry("player.protocol");
        Release client =
                release(protocol).orElseThrow(() -> new IOException("Unknown client release, protocol " + protocol));
        Release server = Optional.ofNullable(header.entries().get("server.protocol"))
                .flatMap(RecordingHeader::release)
                .orElse(client);
        return new RecordedReleases(client, server);
    }

    private static Optional<Release> release(String protocol) {
        return Optional.ofNullable(Protocol.of(Integer.parseInt(protocol)).newest());
    }

    private String entry(String key) throws IOException {
        String value = header.entries().get(key);
        if (value == null) {
            throw new IOException("The recording has no " + key);
        }
        return value;
    }
}
