/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer.group;

import ac.rook.protocol.world.entity.data.serializer.SerializerCodec;

import java.util.List;

public interface SerializerGroup {

    List<SerializerCodec<?>> serializers();
}
