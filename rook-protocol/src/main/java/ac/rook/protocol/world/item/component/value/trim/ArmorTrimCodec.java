/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.trim;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.component.value.equipment.ArmorTrim;
import ac.rook.protocol.world.item.trim.material.TrimMaterial;
import ac.rook.protocol.world.item.trim.material.TrimMaterialDefinition;
import ac.rook.protocol.world.item.trim.pattern.TrimPattern;
import ac.rook.protocol.world.item.trim.pattern.TrimPatternDefinition;

public final class ArmorTrimCodec implements Codec<ArmorTrim> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final Codec<Holder<TrimMaterial, TrimMaterialDefinition>> material;
    private final Codec<Holder<TrimPattern, TrimPatternDefinition>> pattern;
    private final boolean showInTooltip;

    // through 1.21.4 a flag of the tooltip follows the pattern
    public ArmorTrimCodec(
            Codec<Holder<TrimMaterial, TrimMaterialDefinition>> material,
            Codec<Holder<TrimPattern, TrimPatternDefinition>> pattern,
            boolean showInTooltip) {
        this.material = material;
        this.pattern = pattern;
        this.showInTooltip = showInTooltip;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = material.skip(buffer, index, end);
        at = at < 0 ? -1 : pattern.skip(buffer, at, end);
        return at < 0 || !showInTooltip ? at : FLAG.skip(buffer, at, end);
    }

    @Override
    public ArmorTrim decode(Buffer buffer, int index) {
        int patternAt = material.skip(buffer, index, buffer.length());
        ArmorTrim trim = ArmorTrim.of(material.decode(buffer, index), pattern.decode(buffer, patternAt));
        if (!showInTooltip) {
            return trim;
        }
        int flagAt = pattern.skip(buffer, patternAt, buffer.length());
        return trim.withShowInTooltip(FLAG.decode(buffer, flagAt) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, ArmorTrim value) {
        int at = material.encode(buffer, index, value.material());
        at = pattern.encode(buffer, at, value.pattern());
        return showInTooltip ? FLAG.encode(buffer, at, value.showInTooltip() ? 1 : 0) : at;
    }
}
