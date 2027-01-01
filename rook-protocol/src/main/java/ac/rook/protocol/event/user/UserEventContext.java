/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.user;

import ac.rook.protocol.user.ProtocolUser;

public interface UserEventContext {

    ProtocolUser user();

    UserEvent<?> event();

    long nanos();
}
