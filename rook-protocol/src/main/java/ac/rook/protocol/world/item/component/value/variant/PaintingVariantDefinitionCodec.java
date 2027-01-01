/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.variant;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantDefinition;

public final class PaintingVariantDefinitionCodec implements Codec<PaintingVariantDefinition> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final Codec<Identifier> assetId;
    private final NullableCodec<Text> text;

    public PaintingVariantDefinitionCodec(Codec<Identifier> assetId, Codec<Text> text) {
        this.assetId = assetId;
        this.text = new OptionalValueCodec<>(text);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        at = at < 0 ? -1 : VAR_INT.skip(buffer, at, end);
        at = at < 0 ? -1 : assetId.skip(buffer, at, end);
        at = at < 0 ? -1 : text.skip(buffer, at, end);
        return at < 0 ? -1 : text.skip(buffer, at, end);
    }

    @Override
    public PaintingVariantDefinition decode(Buffer buffer, int index) {
        int end = buffer.length();
        int heightAt = VAR_INT.skip(buffer, index, end);
        int assetAt = VAR_INT.skip(buffer, heightAt, end);
        int titleAt = assetId.skip(buffer, assetAt, end);
        int authorAt = text.skip(buffer, titleAt, end);
        return new PaintingVariantDefinition(
                (int) VAR_INT.decode(buffer, index),
                (int) VAR_INT.decode(buffer, heightAt),
                assetId.decode(buffer, assetAt),
                text.decode(buffer, titleAt),
                text.decode(buffer, authorAt));
    }

    @Override
    public int encode(Buffer buffer, int index, PaintingVariantDefinition value) {
        int at = VAR_INT.encode(buffer, index, value.width());
        at = VAR_INT.encode(buffer, at, value.height());
        at = assetId.encode(buffer, at, value.assetId());
        at = text.encode(buffer, at, value.title());
        return text.encode(buffer, at, value.author());
    }
}
