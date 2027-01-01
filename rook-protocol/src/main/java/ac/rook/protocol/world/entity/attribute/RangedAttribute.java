/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute;

import ac.rook.protocol.world.entity.Attribute;

public record RangedAttribute(
        Attribute attribute, double defaultValue, double minValue, double maxValue, boolean sentToClient) {}
