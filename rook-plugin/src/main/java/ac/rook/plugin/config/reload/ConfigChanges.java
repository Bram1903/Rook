/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.reload;

import ac.rook.core.config.RookConfig;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

// hears each change of the configuration once it is in use
public interface ConfigChanges {

    void reloaded(RookConfig before, RookConfig after, @Nullable Plugin by);

    void overridden(RookConfig before, RookConfig after, Plugin by);
}
