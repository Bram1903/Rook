/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration;

import ac.rook.plugin.player.hide.HiddenHealth;

// a plugin that hides the health of players itself
final class HealthIntegration implements Integration {

    private final HiddenHealth health;
    private final String plugin;

    public HealthIntegration(HiddenHealth health, String plugin) {
        this.health = health;
        this.plugin = plugin;
    }

    @Override
    public void start() {
        health.addPlugin(plugin);
    }

    @Override
    public void stop() {
        health.removePlugin(plugin);
    }
}
