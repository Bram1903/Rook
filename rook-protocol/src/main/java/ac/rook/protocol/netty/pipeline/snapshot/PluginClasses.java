/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.netty.pipeline.snapshot;

import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

// read in Paper 26.4: a plugin's class is found by the class loader that defined it
public final class PluginClasses {

    public @Nullable String plugin(Class<?> type) {
        try {
            return JavaPlugin.getProvidingPlugin(type).getName();
        } catch (IllegalArgumentException | IllegalStateException ignored) {
            return null;
        }
    }
}
