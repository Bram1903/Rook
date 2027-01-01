/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config;

import lombok.Getter;

public final class ConfigHolder {

    @Getter
    private volatile RookConfig current;

    public ConfigHolder(RookConfig current) {
        this.current = current;
    }

    public void swap(RookConfig config) {
        current = config;
    }
}
