/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.codec;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.component.check.IntegerRange;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;
import ac.rook.protocol.world.item.component.codec.ComponentStackCodec;
import ac.rook.protocol.world.item.component.codec.ComponentTypeCodec;
import ac.rook.protocol.world.item.component.codec.TemplateStackCodec;
import ac.rook.protocol.world.item.component.codec.nested.ExactComponentsCodec;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;

public final class ItemStackCodecs {
    private final ComponentCodecs codecs = new ComponentCodecs();

    public CodecByProtocol<ItemStack> optional() {
        return protocol -> componentStack(protocol, false, true);
    }

    public CodecByProtocol<ItemStack> nonEmpty() {
        return protocol -> componentStack(protocol, false, false);
    }

    public CodecByProtocol<ItemStack> template() {
        return protocol -> {
            if (protocol.protocol().isBefore(Release.V26_1)) {
                throw new IllegalArgumentException("No stack template before 26.1");
            }
            return new TemplateStackCodec(protocol, new ProtocolComponents(codecs, protocol));
        };
    }

    // from 1.21.5 a client sends a creative stack with the length of each component
    public CodecByProtocol<ItemStack> creativeSlot() {
        return protocol -> {
            Protocol number = protocol.protocol();
            boolean delimited = number.isAtLeast(Release.V1_21_5);
            IntegerRange count = new IntegerRange(1, 99);
            return new CheckedStackCodec(componentStack(protocol, delimited, true), codecs, count);
        };
    }

    public CodecByProtocol<HashedStack> whole() {
        CodecByProtocol<ItemStack> stacks = optional();
        return protocol -> {
            if (protocol.protocol().isAtLeast(Release.V1_21_5)) {
                throw new IllegalArgumentException("Cannot send a whole stack in place of a hashed one from 1.21.5");
            }
            return new WholeStackCodec(stacks.on(protocol));
        };
    }

    public CodecByProtocol<HashedStack> hashed() {
        return protocol -> {
            if (protocol.protocol().isBefore(Release.V1_21_5)) {
                throw new IllegalArgumentException("No hashed stack before 1.21.5");
            }
            return new HashedStackCodec(
                    protocol.registries().registry(Registries.ITEM),
                    new ComponentTypeCodec(codecs, protocol.components().ids()));
        };
    }

    public CodecByProtocol<DataComponentExactPredicate> exactComponents() {
        return protocol -> new ExactComponentsCodec(new ProtocolComponents(codecs, protocol));
    }

    private Codec<ItemStack> componentStack(ProtocolIds protocol, boolean delimited, boolean emptyAllowed) {
        return new ComponentStackCodec(protocol, new ProtocolComponents(codecs, protocol), delimited, emptyAllowed);
    }
}
