/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.profile;

import ac.rook.protocol.network.profile.ProfileProperty;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public record ResolvableProfile(
        @Nullable String name,
        @Nullable UUID id,
        List<ProfileProperty> properties,
        boolean partial,
        @Nullable Identifier body,
        @Nullable Identifier cape,
        @Nullable Identifier elytra,
        @Nullable PlayerModelType model) {
    public ResolvableProfile {
        properties = List.copyOf(properties);
    }

    public static ResolvableProfile of(@Nullable String name, @Nullable UUID id) {
        return new ResolvableProfile(name, id, List.of(), true, null, null, null, null);
    }

    public ResolvableProfile withProperties(List<ProfileProperty> properties) {
        return new ResolvableProfile(name, id, properties, partial, body, cape, elytra, model);
    }

    public ResolvableProfile withPartial() {
        return new ResolvableProfile(name, id, properties, false, body, cape, elytra, model);
    }

    public ResolvableProfile withBody(@Nullable Identifier body) {
        return new ResolvableProfile(name, id, properties, partial, body, cape, elytra, model);
    }

    public ResolvableProfile withCape(@Nullable Identifier cape) {
        return new ResolvableProfile(name, id, properties, partial, body, cape, elytra, model);
    }

    public ResolvableProfile withElytra(@Nullable Identifier elytra) {
        return new ResolvableProfile(name, id, properties, partial, body, cape, elytra, model);
    }

    public ResolvableProfile withModel(@Nullable PlayerModelType model) {
        return new ResolvableProfile(name, id, properties, partial, body, cape, elytra, model);
    }
}
