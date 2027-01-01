/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PlacedBlocks {

    // LivingEntity.completeUsingItem leaves the empty bucket of the milk
    private static final Set<ItemType> EMPTY_BUCKETS = Set.of(ItemType.BUCKET, ItemType.MILK_BUCKET);

    // FlintAndSteelItem.useOn, FireChargeItem.useOn
    private static final Set<ItemType> LIGHTERS = Set.of(ItemType.FLINT_AND_STEEL, ItemType.FIRE_CHARGE);
    private static final Set<BlockType> FIRES = Set.of(BlockType.FIRE, BlockType.SOUL_FIRE);

    private final GameData data;
    private final BlockKinds kinds;
    private final Map<ItemType, List<BlockSummary>> byItem = new HashMap<>();

    PlacedBlocks(GameData data, BlockKinds kinds) {
        this.data = data;
        this.kinds = kinds;
    }

    static boolean lights(ItemStack stack) {
        return LIGHTERS.contains(stack.type());
    }

    // BlockItem.useOn
    public List<BlockSummary> placedOn(SlotContents hand) {
        if (hand.possibleCount() == 1) {
            return placedBy(hand.possible(0).type());
        }
        List<BlockSummary> placed = new ArrayList<>();
        for (int index = 0; index < hand.possibleCount(); index++) {
            placed.addAll(placedBy(hand.possible(index).type()));
        }
        return placed;
    }

    // BucketItem.use, PlaceOnWaterBlockItem.use
    public List<BlockSummary> placedInAir(SlotContents hand) {
        List<BlockSummary> placed = new ArrayList<>();
        for (int index = 0; index < hand.possibleCount(); index++) {
            ItemType item = hand.possible(index).type();
            BlockType poured = poured(item);
            if (poured != null) {
                placed.add(kinds.summary(poured));
            }
            for (BlockSummary block : placedBy(item)) {
                if (PredictedChange.isOnWater(block)) {
                    placed.add(block);
                }
            }
        }
        return placed;
    }

    public List<BlockSummary> placedBy(ItemType item) {
        List<BlockSummary> placed = byItem.get(item);
        if (placed == null) {
            placed = summaries(LIGHTERS.contains(item) ? FIRES : data.placedBlocks(item));
            byItem.put(item, placed);
        }
        return placed;
    }

    // ConcretePowderBlock.getStateForPlacement, which already places what a shape update would make of it
    private List<BlockSummary> summaries(Collection<BlockType> blocks) {
        List<BlockSummary> summaries = new ArrayList<>();
        for (BlockType type : blocks) {
            BlockSummary block = kinds.summary(type);
            BlockSummary updated = kinds.afterShapeUpdate(block);
            summaries.add(block);
            if (updated != null) {
                summaries.add(updated);
            }
        }
        return List.copyOf(summaries);
    }

    private static @Nullable BlockType poured(ItemType item) {
        if (EMPTY_BUCKETS.contains(item)) {
            return BlockType.AIR;
        }
        if (item.equals(ItemType.LAVA_BUCKET)) {
            return BlockType.LAVA;
        }
        if (item.equals(ItemType.POWDER_SNOW_BUCKET)) { // SolidBucketItem
            return null;
        }
        return item.identifier().path().endsWith("bucket") ? BlockType.WATER : null;
    }
}
