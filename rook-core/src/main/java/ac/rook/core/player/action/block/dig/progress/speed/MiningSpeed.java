/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress.speed;

import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.List;

public final class MiningSpeed {

    private static final float HASTE_PER_LEVEL = 0.2F; // Player.getDestroySpeed
    private static final float AIRBORNE_DIVISOR = 5.0F; // Player.getDestroySpeed
    private static final double FATIGUE_PER_LEVEL = 0.3; // Player.getDestroySpeed from 26.3
    private static final float UNBREAKABLE = -1.0F; // BlockBehaviour.getDestroyProgress
    private static final int CORRECT_TOOL = 30; // BlockBehaviour.getDestroyProgress
    private static final int WRONG_TOOL = 100; // BlockBehaviour.getDestroyProgress
    private static final List<ItemType> SWORDS = List.of(
            ItemType.WOODEN_SWORD,
            ItemType.STONE_SWORD,
            ItemType.IRON_SWORD,
            ItemType.GOLDEN_SWORD,
            ItemType.DIAMOND_SWORD,
            ItemType.NETHERITE_SWORD);

    private final boolean fatigueByPower;
    private final boolean bambooFallsToSwords;

    public MiningSpeed(Protocol protocol) {
        this.fatigueByPower = protocol.isAtLeast(Release.V26_3);
        this.bambooFallsToSwords = !protocol.isAtLeast(Release.V1_21_5);
    }

    public float progress(GameData data, ItemStack stack, BlockState state, MiningModifiers modifiers) {
        float hardness = state.hardness();
        if (hardness == UNBREAKABLE) {
            return 0.0F;
        }
        // BambooStalkBlock.getDestroyProgress through 1.21.4
        if (bambooFallsToSwords && bamboo(state.type()) && SWORDS.contains(stack.type())) {
            return 1.0F;
        }
        boolean correct = !state.requiresCorrectToolForDrops() || data.isCorrectToolForDrops(stack, state);
        return speed(data.destroySpeed(stack, state), modifiers) / hardness / (correct ? CORRECT_TOOL : WRONG_TOOL);
    }

    private float speed(float itemSpeed, MiningModifiers modifiers) {
        float speed = itemSpeed;
        if (speed > 1.0F) {
            speed += (float) modifiers.efficiency();
        }
        int haste = modifiers.haste();
        if (haste != Effects.ABSENT) {
            speed *= 1.0F + (haste + 1) * HASTE_PER_LEVEL;
        }
        int fatigue = modifiers.fatigue();
        if (fatigue != Effects.ABSENT) {
            speed *= fatigueScale(fatigue);
        }
        speed *= (float) modifiers.breakSpeed();
        speed *= (float) modifiers.underwaterSpeed();
        return modifiers.onGround() ? speed : speed / AIRBORNE_DIVISOR;
    }

    private float fatigueScale(int amplifier) {
        if (fatigueByPower) {
            return (float) Math.pow(FATIGUE_PER_LEVEL, amplifier + 1);
        }
        return switch (amplifier) {
            case 0 -> 0.3F;
            case 1 -> 0.09F;
            case 2 -> 0.0027F;
            default -> 8.1E-4F;
        };
    }

    private static boolean bamboo(BlockType block) {
        return block.equals(BlockType.BAMBOO) || block.equals(BlockType.BAMBOO_SAPLING);
    }
}
