/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.request;

import ac.rook.core.request.PluginRequest;
import ac.rook.core.request.Requester;
import org.bukkit.plugin.Plugin;

public record PluginRequester(Plugin plugin) implements Requester {

    public static Plugin pluginOf(PluginRequest request) {
        return plugin(request.requester());
    }

    public static Plugin plugin(Requester requester) {
        return ((PluginRequester) requester).plugin();
    }

    @Override
    public String name() {
        return plugin.getName();
    }
}
