/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.dispenser;

import ac.rook.protocol.codec.string.IdentifierCheck;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.component.value.saved.SavedFormat;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

// vanilla also fails on an entry its registry lacks, which is not checked here
public final class DispenseBehaviorFormat implements SavedFormat<Holder<DispenseBehavior, Tag>> {

    @Override
    public @Nullable Holder<DispenseBehavior, Tag> read(@Nullable Tag tag) {
        return switch (tag) {
            case StringTag(String identifier) -> reference(identifier);
            case ListTag definition -> Holder.direct(definition);
            case null, default -> null;
        };
    }

    @Override
    public Tag write(Holder<DispenseBehavior, Tag> value) {
        DispenseBehavior entry = value.entry();
        return entry != null
                ? new StringTag(entry.identifier().toString())
                : Objects.requireNonNull(value.definition());
    }

    private static @Nullable Holder<DispenseBehavior, Tag> reference(String identifier) {
        Identifier parsed = Identifier.parse(identifier);
        return IdentifierCheck.V26_1.allows(parsed) ? Holder.reference(new DispenseBehavior(parsed)) : null;
    }
}
