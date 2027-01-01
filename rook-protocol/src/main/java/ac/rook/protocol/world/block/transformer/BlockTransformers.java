/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.transformer;

import ac.rook.protocol.registry.Identifier;

interface BlockTransformers {
    BlockTransformer HOE = of("hoe");
    BlockTransformer SHOVEL = of("shovel");

    private static BlockTransformer of(String path) {
        return new BlockTransformer(Identifier.withDefaultNamespace(path));
    }
}
