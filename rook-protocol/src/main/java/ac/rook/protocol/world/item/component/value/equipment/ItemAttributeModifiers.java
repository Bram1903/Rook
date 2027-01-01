/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.equipment.EquipmentSlotGroup;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record ItemAttributeModifiers(List<Entry> modifiers, boolean showInTooltip) {
    public ItemAttributeModifiers {
        modifiers = List.copyOf(modifiers);
    }

    public record Entry(Attribute attribute, AttributeModifier modifier, EquipmentSlotGroup slot, Display display) {
        public static Entry of(Attribute attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
            return new Entry(attribute, modifier, slot, Display.DEFAULT);
        }

        public Entry withDisplay(Display display) {
            return new Entry(attribute, modifier, slot, display);
        }
    }

    public static final class Display {
        public static final Display DEFAULT = new Display("default", null);
        public static final Display HIDDEN = new Display("hidden", null);

        private final String name;
        private final @Nullable Text text;

        private Display(String name, @Nullable Text text) {
            this.name = name;
            this.text = text;
        }

        public static Display override(Text text) {
            return new Display("override", Objects.requireNonNull(text));
        }

        public @Nullable Text text() {
            return text;
        }

        @Override
        public boolean equals(@Nullable Object other) {
            return other instanceof Display that && that.name.equals(name) && Objects.equals(that.text, text);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, text);
        }

        @Override
        public String toString() {
            return text == null ? name : name + "[" + text + "]";
        }
    }

    public static ItemAttributeModifiers of(List<Entry> modifiers) {
        return new ItemAttributeModifiers(modifiers, true);
    }

    public ItemAttributeModifiers withShowInTooltip(boolean showInTooltip) {
        return new ItemAttributeModifiers(modifiers, showInTooltip);
    }
}
