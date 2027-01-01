/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.request;

import ac.rook.plugin.storage.object.Sha256;

import java.net.URI;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.util.Map;

// what is sent, with the checksum of its content. The bytes are those on their way in either direction
record S3Request(
        String method, URI uri, Map<String, String> headers, BodyPublisher content, String sha256, long bytes) {

    private static final String NOTHING = Sha256.of(new byte[0]);

    static S3Request get(URI uri, Map<String, String> headers, long bytes) {
        return new S3Request("GET", uri, headers, BodyPublishers.noBody(), NOTHING, bytes);
    }

    static S3Request put(URI uri, BodyPublisher content, String sha256) {
        return new S3Request("PUT", uri, Map.of(), content, sha256, content.contentLength());
    }

    static S3Request delete(URI uri) {
        return new S3Request("DELETE", uri, Map.of(), BodyPublishers.noBody(), NOTHING, 0);
    }
}
