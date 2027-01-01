/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.data;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record BlockItemStateProperties(Map<String, String> properties) {
    public BlockItemStateProperties {
        properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }
}
