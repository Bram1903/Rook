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

// read in Floodgate 2.2.5: FloodgateApi.getInstance().isFloodgatePlayer(uuid), the same classes on every server
final class FloodgateLookup implements BedrockLookup {
    private static final String API = "org.geysermc.floodgate.api.FloodgateApi";

    private final Method instance;
    private final Method floodgatePlayer;

    private FloodgateLookup(Method instance, Method floodgatePlayer) {
        this.instance = instance;
        this.floodgatePlayer = floodgatePlayer;
    }

    static @Nullable FloodgateLookup find(ClassLoader loader) {
        try {
            Class<?> api = Class.forName(API, false, loader);
            return new FloodgateLookup(api.getMethod("getInstance"), api.getMethod("isFloodgatePlayer", UUID.class));
        } catch (ReflectiveOperationException | LinkageError absent) {
            return null;
        }
    }

    // the instance is null until Floodgate is enabled
    @Override
    public boolean bedrock(UUID uniqueId) {
        try {
            Object api = instance.invoke(null);
            return api != null && Boolean.TRUE.equals(floodgatePlayer.invoke(api, uniqueId));
        } catch (ReflectiveOperationException | RuntimeException failed) {
            return false;
        }
    }
}
