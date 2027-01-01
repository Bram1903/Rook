/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod;

import ac.rook.protocol.user.ProtocolUser;

// Forge fixes MC-10657 with LocalPlayer.updateSyncFields: the new player of a respawn keeps what the one before it last
// sent, where that of vanilla starts over
public final class ForgeClient {

    private static final String BRAND = "forge";

    private ForgeClient() {}

    public static boolean keepsLastSent(ProtocolUser user) {
        return BRAND.equals(user.clientBrand());
    }
}
