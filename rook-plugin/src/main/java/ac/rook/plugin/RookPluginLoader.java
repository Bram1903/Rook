/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin;

import ac.rook.jar.JarIntegrity;
import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;

public final class RookPluginLoader implements PluginLoader {
    @Override
    public void classloader(PluginClasspathBuilder builder) {
        JarIntegrity.verify(builder.getContext().getPluginSource());
    }
}
