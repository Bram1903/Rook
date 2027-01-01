/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.NestedStackEnds;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;
import ac.rook.protocol.world.item.component.codec.ComponentStackCodec;
import ac.rook.protocol.world.item.component.codec.ComponentTypeCodec;
import ac.rook.protocol.world.item.component.codec.StackItems;
import ac.rook.protocol.world.item.component.codec.TemplateStackCodec;
import ac.rook.protocol.world.item.component.codec.nested.ExactComponentsCodec;
import ac.rook.protocol.world.item.component.codec.nested.ItemOnlyCodec;
import ac.rook.protocol.world.item.component.codec.nested.OptionalTemplateCodec;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class StackParts {
    // vanilla reads a saved tag 512 deep, and a stack in a stack takes at least two of them
    private static final int MAX_DEPTH = 256;

    private final ComponentCodecs codecs;
    private final ProtocolIds protocol;
    private final int depth;
    private final @Nullable ResolvedComponent<?>[] shallower;
    private volatile @Nullable ProtocolComponents components;

    StackParts(ComponentCodecs codecs, ProtocolIds protocol, int depth, @Nullable ResolvedComponent<?>[] shallower) {
        this.codecs = codecs;
        this.protocol = protocol;
        this.depth = depth;
        this.shallower = shallower;
    }

    public Codec<ItemStack> optionalStack() {
        return new Level<>(components -> new ComponentStackCodec(protocol, components, false, true));
    }

    public Codec<ItemStack> stack() {
        return new Level<>(components -> new ComponentStackCodec(protocol, components, false, false));
    }

    public Codec<ItemStack> template() {
        return new Level<>(components -> new TemplateStackCodec(protocol, components));
    }

    public Codec<ItemStack> optionalTemplate() {
        return new Level<>(components -> new OptionalTemplateCodec(
                new TemplateStackCodec(protocol, components), items(components).empty(0)));
    }

    public Codec<ItemStack> item() {
        return new Level<>(components -> new ItemOnlyCodec(items(components)));
    }

    public Codec<DataComponentExactPredicate> exactComponents() {
        return new Level<>(ExactComponentsCodec::new);
    }

    private StackItems items(ProtocolComponents components) {
        return new StackItems(protocol.registries().registry(Registries.ITEM), components);
    }

    public Codec<DataComponentType<?>> componentType() {
        return new ComponentTypeCodec(codecs, protocol.components().ids());
    }

    private @Nullable ProtocolComponents components() {
        if (depth > MAX_DEPTH) {
            return null;
        }
        ProtocolComponents built = components;
        if (built == null) {
            built = new ProtocolComponents(codecs, protocol, depth, shallower);
            components = built;
        }
        return built;
    }

    private final class Level<T> implements Codec<T> {
        private final Function<ProtocolComponents, Codec<T>> make;
        private volatile @Nullable Codec<T> stack;

        private Level(Function<ProtocolComponents, Codec<T>> make) {
            this.make = make;
        }

        private @Nullable Codec<T> stack() {
            Codec<T> built = stack;
            ProtocolComponents level = built == null ? components() : null;
            if (level != null) {
                built = make.apply(level);
                stack = built;
            }
            return built;
        }

        @Override
        public int skip(Buffer buffer, int index, int end) {
            Codec<T> codec = stack();
            if (codec == null) {
                return -1;
            }
            NestedStackEnds ends = buffer.nestedStackEnds();
            if (ends == null) {
                return codec.skip(buffer, index, end);
            }
            int known = ends.end(index);
            if (known >= 0) {
                return known;
            }
            int place = ends.open(index);
            int at = codec.skip(buffer, index, end);
            ends.close(place, at);
            return at;
        }

        @Override
        public T decode(Buffer buffer, int index) {
            return deepest().decode(buffer, index);
        }

        @Override
        public int encode(Buffer buffer, int index, T value) {
            return deepest().encode(buffer, index, value);
        }

        private Codec<T> deepest() {
            Codec<T> codec = stack();
            if (codec == null) {
                throw new IllegalArgumentException("Cannot nest a stack deeper than " + MAX_DEPTH);
            }
            return codec;
        }
    }
}
