/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.reload;

import ac.rook.plugin.config.LoadedConfig;

import java.util.List;

@FunctionalInterface
public interface ReloadListener {

    void reloaded(LoadedConfig read, List<SettingChange> changes);
}
