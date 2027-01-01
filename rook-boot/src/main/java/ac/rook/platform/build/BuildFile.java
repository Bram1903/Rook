/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.build;

import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public record BuildFile(URI address, String sha512) {

    private static final Pattern SHA512 = Pattern.compile("[0-9a-f]{128}");

    public static Optional<BuildFile> of(@Nullable String url, @Nullable String sha512, URI platform) {
        if (url == null || sha512 == null) {
            return Optional.empty();
        }
        String hash = sha512.toLowerCase(Locale.ROOT);
        if (!SHA512.matcher(hash).matches()) {
            return Optional.empty();
        }
        return address(url, platform).map(address -> new BuildFile(address, hash));
    }

    private static Optional<URI> address(String url, URI platform) {
        try {
            return Optional.of(platform.resolve(url))
                    .filter(address -> platform.getScheme().equals(address.getScheme()) && address.getHost() != null);
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
