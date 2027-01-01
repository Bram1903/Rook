/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.request;

import ac.rook.plugin.storage.config.S3Config;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

// the addresses of a bucket, with the bucket in the path since not every server has a name for each bucket
record S3Address(String bucket, String prefix) {

    private static final String UNRESERVED = "-._~";

    static S3Address of(S3Config config) {
        String endpoint = config.endpoint().replaceAll("/+$", "");
        URI uri = URI.create(endpoint.contains("://") ? endpoint : "https://" + endpoint);
        if (uri.getHost() == null) {
            throw new IllegalArgumentException("Invalid URL: " + config.endpoint());
        }
        return new S3Address(uri + "/" + encode(config.bucket(), false), config.prefix());
    }

    URI object(String key) {
        return URI.create(bucket + "/" + encode(prefix + key, true));
    }

    // the first page where the token is empty
    URI list(String start, boolean foldersOnly, String token) {
        Map<String, String> query = new TreeMap<>(Map.of("list-type", "2", "prefix", prefix + start));
        if (foldersOnly) {
            query.put("delimiter", "/");
        }
        if (!token.isEmpty()) {
            query.put("continuation-token", token);
        }
        return URI.create(bucket + "?" + query(query));
    }

    // in the order and the encoding a signature needs
    static String query(Map<String, String> sorted) {
        return new TreeMap<>(sorted)
                .entrySet().stream()
                        .map(each -> encode(each.getKey(), false) + "=" + encode(each.getValue(), false))
                        .collect(Collectors.joining("&"));
    }

    private static String encode(String text, boolean path) {
        StringBuilder encoded = new StringBuilder();
        for (byte each : text.getBytes(StandardCharsets.UTF_8)) {
            char character = (char) (each & 0xFF);
            boolean plain = character < 128 && Character.isLetterOrDigit(character)
                    || UNRESERVED.indexOf(character) >= 0
                    || path && character == '/';
            encoded.append(plain ? String.valueOf(character) : "%%%02X".formatted(each & 0xFF));
        }
        return encoded.toString();
    }
}
