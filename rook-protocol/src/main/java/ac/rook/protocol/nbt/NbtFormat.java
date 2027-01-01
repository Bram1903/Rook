/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public record NbtFormat(int listBytes, boolean wrapsLists) {

    public static NbtFormat of(Protocol protocol) {
        return protocol.isBefore(Release.V1_21_5) ? new NbtFormat(37, false) : new NbtFormat(36, true);
    }

    // vanilla wrapped a mixed list of texts before it wrapped other lists
    public NbtFormat withWrappedLists() {
        return new NbtFormat(listBytes, true);
    }
}
