/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group;

import ac.rook.protocol.world.item.component.codec.ComponentCodec;

import java.util.List;

public interface ComponentGroup {

    List<ComponentCodec<?>> components();
}
