/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume;

public final class ItemUseAnimation {
    public static final ItemUseAnimation NONE = new ItemUseAnimation("none");
    public static final ItemUseAnimation EAT = new ItemUseAnimation("eat");
    public static final ItemUseAnimation DRINK = new ItemUseAnimation("drink");
    public static final ItemUseAnimation BLOCK = new ItemUseAnimation("block");
    public static final ItemUseAnimation BOW = new ItemUseAnimation("bow");
    public static final ItemUseAnimation TRIDENT = new ItemUseAnimation("trident");
    public static final ItemUseAnimation CROSSBOW = new ItemUseAnimation("crossbow");
    public static final ItemUseAnimation SPYGLASS = new ItemUseAnimation("spyglass");
    public static final ItemUseAnimation TOOT_HORN = new ItemUseAnimation("toot_horn");
    public static final ItemUseAnimation BRUSH = new ItemUseAnimation("brush");
    public static final ItemUseAnimation BUNDLE = new ItemUseAnimation("bundle");
    public static final ItemUseAnimation SPEAR = new ItemUseAnimation("spear");

    private final String name;

    private ItemUseAnimation(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
