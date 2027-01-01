/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.network.profile.ProfilePublicKey;

import java.util.UUID;

public record RemoteChatSession(UUID sessionId, ProfilePublicKey publicKey) {}
