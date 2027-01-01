/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import java.util.List;
import java.util.UUID;

public record GameProfile(UUID id, String name, List<ProfileProperty> properties) {
    public GameProfile {
        properties = List.copyOf(properties);
    }

    public static GameProfile of(UUID id, String name) {
        return new GameProfile(id, name, List.of());
    }

    public GameProfile withId(UUID id) {
        return new GameProfile(id, name, properties);
    }

    public GameProfile withProperties(List<ProfileProperty> properties) {
        return new GameProfile(id, name, properties);
    }
}
