/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.paper;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

public enum GuiSound {
    OPEN("block.cherry_wood_button.click_on"),
    BACK("block.cherry_wood_button.click_off"),
    CLOSE("ui.toast.out"),
    CHANGE("item.spyglass.use"),
    DENIED("entity.villager.no");

    private static final float VOLUME = 0.5f;

    private final Sound sound;

    GuiSound(String name) {
        this.sound = Sound.sound(Key.key(name), Sound.Source.MASTER, VOLUME, 1.0f);
    }

    public void play(Player player) {
        player.playSound(sound);
    }
}
