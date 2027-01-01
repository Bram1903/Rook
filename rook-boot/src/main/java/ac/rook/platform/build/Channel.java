/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.build;

import java.util.Locale;
import java.util.Optional;

public enum Channel {
    RELEASE,
    ALPHA;

    public static Optional<Channel> named(String name) {
        for (Channel channel : values()) {
            if (channel.key().equals(name)) {
                return Optional.of(channel);
            }
        }
        return Optional.empty();
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    boolean includes(Channel other) {
        return this == ALPHA || other == RELEASE;
    }
}
