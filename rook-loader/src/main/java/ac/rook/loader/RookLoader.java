/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader;

import ac.rook.boot.RookBootstrap;
import ac.rook.boot.RookContext;
import ac.rook.loader.runtime.RuntimeStore;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ServiceLoader;

public final class RookLoader extends JavaPlugin {

    private static final String ROOK_DIRECTORY = "Rook"; // the same as without the loader

    private URLClassLoader runtimeClassLoader;
    private RookBootstrap runtime;

    @Override
    public void onLoad() {
        Path active = active(getDataPath());

        runtimeClassLoader = new URLClassLoader(
                "rook-runtime", new URL[] {url(active)}, getClass().getClassLoader());

        runtime = ServiceLoader.load(RookBootstrap.class, runtimeClassLoader)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No RookBootstrap in " + active));

        runtime.load(new RookContext(this, getDataPath().getParent().resolve(ROOK_DIRECTORY), getSLF4JLogger(), true));
    }

    @Override
    public void onEnable() {
        runtime.enable();
    }

    @Override
    public void onDisable() {
        if (runtime != null) {
            runtime.disable();
            runtime = null;
        }

        if (runtimeClassLoader != null) {
            try {
                runtimeClassLoader.close();
            } catch (IOException e) {
                getSLF4JLogger().warn("Failed to close the runtime class loader", e);
            }
            runtimeClassLoader = null;
        }
    }

    private static Path active(Path directory) {
        try {
            return RuntimeStore.current(directory);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load Rook: " + e.getMessage(), e);
        }
    }

    private static URL url(Path jar) {
        try {
            return jar.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Invalid runtime path: " + jar, e);
        }
    }
}
