/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.payload;

import ac.rook.protocol.network.payload.type.NamedPayloadType;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.registry.Identifier;

import java.util.List;

public interface Payloads {
    PayloadType<BrandPayload> BRAND = new NamedPayloadType<>(Identifier.withDefaultNamespace("brand"));
    PayloadType<List<String>> REGISTER = new NamedPayloadType<>(Identifier.withDefaultNamespace("register"));
    PayloadType<List<String>> UNREGISTER = new NamedPayloadType<>(Identifier.withDefaultNamespace("unregister"));
}
