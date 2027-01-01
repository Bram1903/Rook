/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

public final class ProfilePublicKey {
    private final Instant expiresAt;
    private final byte[] key;
    private final byte[] signature;

    private ProfilePublicKey(Instant expiresAt, byte[] key, byte[] signature) {
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.key = key.clone();
        this.signature = signature.clone();
    }

    public static ProfilePublicKey of(Instant expiresAt, byte[] key, byte[] signature) {
        return new ProfilePublicKey(expiresAt, key, signature);
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public byte[] key() {
        return key.clone();
    }

    public byte[] signature() {
        return signature.clone();
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ProfilePublicKey publicKey
                && publicKey.expiresAt.equals(expiresAt)
                && Arrays.equals(publicKey.key, key)
                && Arrays.equals(publicKey.signature, signature);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * expiresAt.hashCode() + Arrays.hashCode(key)) + Arrays.hashCode(signature);
    }

    @Override
    public String toString() {
        return "ProfilePublicKey[expiresAt=" + expiresAt + ", key=" + key.length + " bytes, signature="
                + signature.length + " bytes]";
    }
}
