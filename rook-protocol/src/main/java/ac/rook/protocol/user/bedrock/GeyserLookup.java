/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.user.bedrock;

import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.UUID;

// read in Geyser's base API 1.0.3: Geyser.isRegistered() and Geyser.api().isBedrockPlayer(uuid), on every server
final class GeyserLookup implements BedrockLookup {
    private static final String GEYSER = "org.geysermc.api.Geyser";
    private static final String API = "org.geysermc.api.GeyserApiBase";

    private final Method registered;
    private final Method api;
    private final Method bedrockPlayer;

    private GeyserLookup(Method registered, Method api, Method bedrockPlayer) {
        this.registered = registered;
        this.api = api;
        this.bedrockPlayer = bedrockPlayer;
    }

    static @Nullable GeyserLookup find(ClassLoader loader) {
        try {
            Class<?> geyser = Class.forName(GEYSER, false, loader);
            Class<?> base = Class.forName(API, false, loader);
            return new GeyserLookup(
                    geyser.getMethod("isRegistered"),
                    geyser.getMethod("api"),
                    base.getMethod("isBedrockPlayer", UUID.class));
        } catch (ReflectiveOperationException | LinkageError absent) {
            return null;
        }
    }

    @Override
    public boolean bedrock(UUID uniqueId) {
        try {
            return Boolean.TRUE.equals(registered.invoke(null))
                    && Boolean.TRUE.equals(bedrockPlayer.invoke(api.invoke(null), uniqueId));
        } catch (ReflectiveOperationException | RuntimeException failed) {
            return false;
        }
    }
}
