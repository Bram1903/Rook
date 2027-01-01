/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.nbt.tag.ByteTag;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.FloatTag;
import ac.rook.protocol.nbt.tag.IntArrayTag;
import ac.rook.protocol.nbt.tag.ListTag;
import ac.rook.protocol.nbt.tag.StringTag;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PaperTextTest {

    @Test
    void keepsStyle() {
        ListTag shadow = new ListTag(List.of(new FloatTag(1), new FloatTag(0.5F), new FloatTag(0), new FloatTag(1)));
        CompoundTag entity = CompoundTag.builder()
                .put("action", new StringTag("show_entity"))
                .put("id", new StringTag("minecraft:pig"))
                .put("uuid", IntArrayTag.of(new int[] {0, 1, 0, 2}))
                .build();
        Text text = new Text(red("Sword")
                .put("bold", new ByteTag((byte) 1))
                .put("italic", new ByteTag((byte) 0))
                .put("shadow_color", shadow)
                .put("hover_event", entity)
                .build());

        assertThat(PaperProtocol.component(text))
                .isEqualTo(Component.text("Sword", NamedTextColor.RED)
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false)
                        .shadowColor(ShadowColor.shadowColor(255, 127, 0, 255))
                        .hoverEvent(HoverEvent.showEntity(Key.key("pig"), new UUID(1, 2))));
    }

    @Test
    void keepsTranslations() {
        Text text = Text.translatable(
                        "block.minecraft.chest",
                        Text.literal("1"),
                        new Text(red("two").build()))
                .withFallback("Chest");

        assertThat(PaperProtocol.component(text))
                .isEqualTo(Component.translatable()
                        .key("block.minecraft.chest")
                        .fallback("Chest")
                        .arguments(Component.text("1"), Component.text("two", NamedTextColor.RED))
                        .build());
    }

    @Test
    void keepsChildren() {
        Text child = new Text(red("b").build()).append(Text.translatable("key.jump"));
        Text text = Text.literal("a \"quoted\"\n").append(child).append(Text.literal("c"));

        assertThat(PaperProtocol.component(text))
                .isEqualTo(Component.text("a \"quoted\"\n")
                        .append(Component.text("b", NamedTextColor.RED).append(Component.translatable("key.jump")))
                        .append(Component.text("c")));
    }

    private static CompoundTag.Builder red(String text) {
        return CompoundTag.builder().put("text", new StringTag(text)).put("color", new StringTag("red"));
    }
}
