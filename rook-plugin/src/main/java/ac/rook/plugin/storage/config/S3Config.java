/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.config;

import java.util.regex.Pattern;

// where a bucket is and the keys to it
public record S3Config(
        String endpoint, String region, String bucket, String prefix, String accessKey, String secretKey) {

    private static final Pattern LOCAL = Pattern.compile("^http://(localhost|127\\.[0-9.]+|\\[::1])(:|/|$)");

    // whether anybody on the way to the server can read and change what is sent
    public boolean unencrypted() {
        return endpoint.startsWith("http://") && !LOCAL.matcher(endpoint).find();
    }

    // without the keys
    @Override
    public String toString() {
        return endpoint + "/" + bucket + "/" + prefix;
    }
}
