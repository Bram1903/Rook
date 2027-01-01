/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.lock;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.component.value.saved.SavedFormat;
import org.jspecify.annotations.Nullable;

public final class LockPredicateFormat implements SavedFormat<LockCode> {

    @Override
    public @Nullable LockCode read(@Nullable Tag tag) {
        return tag == null ? null : new LockCode(tag);
    }

    @Override
    public Tag write(LockCode value) {
        return value.predicate();
    }
}
