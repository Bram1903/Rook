/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.consume.Consumable;
import ac.rook.protocol.world.item.component.value.use.UseEffects;

import java.util.Set;

public final class UsableItems {

    private static final Set<ItemType> STARTS_USING = Set.of(
            ItemType.BOW,
            ItemType.CROSSBOW,
            ItemType.TRIDENT,
            ItemType.SHIELD,
            ItemType.SPYGLASS,
            ItemType.GOAT_HORN,
            ItemType.ENDER_EYE);
    // a loaded crossbow shoots, an eye of ender is thrown and a bundle throws what it holds
    private static final Set<ItemType> USED_INSTANTLY = Set.of(ItemType.CROSSBOW, ItemType.ENDER_EYE);
    private static final Set<ItemType> FILLED = Set.of(ItemType.GLASS_BOTTLE, ItemType.BUCKET, ItemType.BOWL);

    private static final Set<ItemType> THROWN = Set.of(
            ItemType.EXPERIENCE_BOTTLE,
            ItemType.SPLASH_POTION,
            ItemType.LINGERING_POTION,
            ItemType.SNOWBALL,
            ItemType.ENDER_PEARL,
            ItemType.WIND_CHARGE,
            ItemType.EGG,
            ItemType.BLUE_EGG,
            ItemType.BROWN_EGG);

    // whose class overrides Item.use, so that a component the server adds starts nothing
    private static final Set<String> OVERRIDES_USE = Set.of(
            "bow",
            "crossbow",
            "trident",
            "goat_horn",
            "ender_eye",
            "ender_pearl",
            "wind_charge",
            "firework_rocket",
            "fishing_rod",
            "carrot_on_a_stick",
            "warped_fungus_on_a_stick",
            "glass_bottle",
            "experience_bottle",
            "splash_potion",
            "lingering_potion",
            "snowball",
            "ice_ball",
            "map",
            "writable_book",
            "written_book",
            "knowledge_book",
            "lily_pad",
            "frogspawn");
    private static final Set<String> OVERRIDES_USE_BY_SUFFIX = Set.of("bucket", "bundle", "boat", "raft", "egg");
    private static final Set<String> KEEPS_USE =
            Set.of("milk_bucket", "powder_snow_bucket", "dragon_egg", "sniffer_egg", "turtle_egg");

    private UsableItems() {}

    static boolean overridesUse(ItemType type) {
        String name = type.identifier().path();
        return !KEEPS_USE.contains(name)
                && (OVERRIDES_USE.contains(name)
                        || OVERRIDES_USE_BY_SUFFIX.contains(name.substring(name.lastIndexOf('_') + 1)));
    }

    // once UseTracker took the one thrown
    public static boolean certainlyThrown(SlotContents used) {
        return !used.mayHoldOther() && used.minCount() >= 0 && used.all(stack -> THROWN.contains(stack.type()));
    }

    public static boolean onlyStartsUsing(SlotContents hand) {
        return !hand.mayHoldOther() && hand.all(stack -> usedOverTime(stack) && !usedInstantly(stack));
    }

    private static boolean usedInstantly(ItemStack stack) {
        return USED_INSTANTLY.contains(stack.type()) || stack.has(DataComponentType.BUNDLE_CONTENTS);
    }

    public static boolean usedOverTime(ItemStack stack) {
        return startsUsing(stack) && !consumedInstantly(stack);
    }

    static boolean consumedOverTime(ItemStack stack) {
        return stack.has(DataComponentType.CONSUMABLE) && !consumedInstantly(stack);
    }

    // Consumable.consumeTicks
    public static boolean consumedInstantly(ItemStack stack) {
        Consumable consumable = stack.get(DataComponentType.CONSUMABLE);
        return consumable != null && (int) (consumable.consumeSeconds() * TickRate.TICKS_PER_SECOND) <= 0;
    }

    static boolean mayStartUsing(SlotContents hand) {
        return hand.any(UsableItems::startsUsing) || mayHoldUnseen(hand);
    }

    static boolean certainlyStartsUsing(SlotContents hand) {
        return hand.all(UsableItems::startsUsing);
    }

    // BrushItem.useOn, and BlockItem.useOn where it places nothing
    static boolean mayUseOnBlock(SlotContents hand) {
        return mayHoldUnseen(hand)
                || mayBeBrush(hand)
                || hand.has(DataComponentType.CONSUMABLE).canBeTrue();
    }

    private static boolean mayHoldUnseen(SlotContents hand) {
        return hand.mayHoldOther() || hand.predicted() && hand.any(UsableItems::mayBeFilled);
    }

    // LocalPlayer.itemUseSpeedMultiplier
    static boolean slows(ItemStack stack) {
        UseEffects effects = stack.get(DataComponentType.USE_EFFECTS);
        return effects == null || effects.speedMultiplier() < 1.0F;
    }

    static boolean mayBeBrush(SlotContents hand) {
        return hand.isHolding(ItemType.BRUSH).canBeTrue();
    }

    // ItemUtils.createFilledResult and Allay.mobInteract, whose item the client has before the server sends it
    private static boolean mayBeFilled(ItemStack stack) {
        return stack.isEmpty() || FILLED.contains(stack.type());
    }

    private static boolean startsUsing(ItemStack stack) {
        return STARTS_USING.contains(stack.type())
                || stack.type().identifier().path().endsWith("bundle")
                || stack.has(DataComponentType.CONSUMABLE)
                || stack.has(DataComponentType.BLOCKS_ATTACKS)
                || stack.has(DataComponentType.KINETIC_WEAPON);
    }
}
