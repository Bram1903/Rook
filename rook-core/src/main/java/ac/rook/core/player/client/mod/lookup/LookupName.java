/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.config.mod.ModKey;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.RenameItem;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.Optional;

public record LookupName(int index, String shown) {

    private static final char SEPARATOR = '|';
    private static final int MAX_LENGTH = 50; // AnvilScreen.name

    // the index makes each name differ from the one before, as AnvilMenu.setItemName sends no name twice
    static Text of(int index, ModKey key) {
        Text shown = switch (key.kind()) {
            case TRANSLATION -> Text.translatable(key.name()).withFallback("");
            case KEYBIND -> Text.keybind(key.name());
        };
        return Text.literal(Integer.toString(index, Character.MAX_RADIX) + SEPARATOR)
                .append(shown);
    }

    public static Optional<LookupName> of(RenameItem packet) {
        String name = SmallCapitals.toLetters(packet.name());
        int separator = name.indexOf(SEPARATOR);
        if (separator <= 0) {
            return Optional.empty();
        }
        String shown = name.substring(separator + 1);
        return index(name.substring(0, separator)).map(index -> new LookupName(index, shown));
    }

    // KeyMapping.createNameSupplier shows the name itself where the client has no such key binding, and so do mods that
    // hide the translations
    public boolean knows(ModKey key) {
        String name = key.name();
        int room = MAX_LENGTH - Integer.toString(index, Character.MAX_RADIX).length() - 1;
        return !shown.isEmpty() && !shown.equalsIgnoreCase(name.substring(0, Math.min(name.length(), room)));
    }

    public static Optional<ModKey> key(ContainerSetSlot packet) {
        Text name = packet.containerId() == LookupScreen.CONTAINER_ID
                ? packet.item().get(DataComponentType.CUSTOM_NAME)
                : null;
        if (name == null || name.children().size() != 1) {
            return Optional.empty();
        }
        Text key = name.children().getFirst();
        String translation = key.translationKey();
        if (translation != null) {
            return Optional.of(new ModKey(ModKey.Kind.TRANSLATION, translation));
        }
        return Optional.ofNullable(key.keybind()).map(keybind -> new ModKey(ModKey.Kind.KEYBIND, keybind));
    }

    private static Optional<Integer> index(String written) {
        try {
            return Optional.of(Integer.parseInt(written, Character.MAX_RADIX));
        } catch (NumberFormatException _) {
            return Optional.empty();
        }
    }
}
