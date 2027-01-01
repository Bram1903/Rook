/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import lombok.Getter;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

// Rook's colours. Each has a tag of its name in messages.yml, except the shadow
public enum Palette {
    MARK(0xE0A43E),
    NAME(0xEBE5D9),
    LABEL(0xEBE5D9),
    BODY(0xB5AA95),
    DIVIDER(0x9B9486),
    ON(0x4ADE80),
    OFF(0xFB7185),
    NOTICE(0xFFFF55),
    HEADING(0x45403A),
    SHADOW(0x261E12);

    private static final Set<Palette> TAGS = EnumSet.complementOf(EnumSet.of(SHADOW));

    @Getter
    private final TextColor colour;

    Palette(int colour) {
        this.colour = TextColor.color(colour);
    }

    static TagResolver tags() {
        return TagResolver.resolver(TAGS.stream().map(Palette::tag).toList());
    }

    private TagResolver tag() {
        return Placeholder.styling(name().toLowerCase(Locale.ROOT), colour);
    }
}
