/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.trim;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.string.IdentifierCheck;
import ac.rook.protocol.codec.string.StringCodec;

public final class AssetPathCodec implements Codec<String> {
    private static final StringCodec TEXT = new StringCodec();

    private final boolean checked;

    // from 1.21.5 through 26.2 vanilla fails on a suffix of a texture that is no path of an identifier
    public AssetPathCodec(boolean checked) {
        this.checked = checked;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = TEXT.skip(buffer, index, end);
        return next < 0 || (checked && !IdentifierCheck.validPath(TEXT.decode(buffer, index))) ? -1 : next;
    }

    @Override
    public String decode(Buffer buffer, int index) {
        return TEXT.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, String value) {
        if (checked && !IdentifierCheck.validPath(value)) {
            throw new IllegalArgumentException(
                    "Expected only the path of an identifier in this release but got " + value);
        }
        return TEXT.encode(buffer, index, value);
    }
}
