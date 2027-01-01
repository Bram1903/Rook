/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin;

import ac.rook.boot.RookContext;
import ac.rook.core.RookLogger;
import org.bukkit.plugin.java.JavaPlugin;

public final class RookPlugin extends JavaPlugin {

    private final RookRuntime runtime = new RookRuntime();

    @Override
    public void onLoad() {
        runtime.load(new RookContext(this, getDataPath(), RookLogger.LOG, false));
    }

    @Override
    public void onEnable() {
        runtime.enable();
    }

    @Override
    public void onDisable() {
        runtime.disable();
    }
}
