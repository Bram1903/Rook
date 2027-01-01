/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.TamableAnimal;
import ac.rook.protocol.world.entity.data.field.animal.equine.AbstractHorse;
import ac.rook.protocol.world.entity.data.field.animal.equine.HorseFlag;
import ac.rook.protocol.world.entity.data.field.living.AgeableMob;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;

import java.util.Set;

// LivingEntity.canUseSlot, without which a saddle in the slot from 1.21.5 on steers nothing
final class SaddleSlot {

    // Llama.canUseSlot, though a saddle allows no llama since 1.21.6, but by its own data
    private static final Set<EntityType> LLAMAS = Set.of(EntityType.LLAMA, EntityType.TRADER_LLAMA);
    private static final Set<EntityType> UNDEAD = Set.of(EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);
    private static final Set<EntityType> TAMED = Set.of(
            EntityType.DONKEY,
            EntityType.MULE,
            EntityType.SKELETON_HORSE,
            EntityType.ZOMBIE_HORSE,
            EntityType.NAUTILUS,
            EntityType.ZOMBIE_NAUTILUS);
    private static final int TAME = 4; // TamableAnimal.isTame

    private final SplitState<Boolean> baby;
    private final SplitState<Boolean> tame;
    private final boolean takesAnyItem; // before LivingEntity.hasValidEquippableItemForSlot
    private final boolean always;
    private final boolean mayFit;
    private final boolean needsTame;

    SaddleSlot(EntityType type, Protocol protocol, Transactions transactions) {
        this.takesAnyItem = !protocol.isAtLeast(Release.V1_21_6);
        this.mayFit = !takesAnyItem && LLAMAS.contains(type);
        this.always = !protocol.isAtLeast(Release.V1_21_5)
                || EntityType.HORSE.equals(type)
                || LLAMAS.contains(type)
                || UNDEAD.contains(type) && protocol.isAtLeast(Release.V1_21_11);
        this.needsTame = TAMED.contains(type);
        this.baby = transactions.splitState(false);
        this.tame = transactions.splitState(false);
    }

    TriState usable() {
        if (mayFit) {
            return TriState.UNKNOWN;
        }
        if (always) {
            return TriState.TRUE;
        }
        TriState grown = baby.is(false);
        return needsTame ? grown.and(tame.is(true)) : grown;
    }

    boolean fits(ItemStack stack) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        boolean saddle = equippable != null && EquipmentSlot.SADDLE.equals(equippable.slot());
        return !stack.isEmpty() && (takesAnyItem || saddle);
    }

    void update(EntityData data) {
        Boolean isBaby = data.get(AgeableMob.BABY);
        if (isBaby != null) {
            baby.set(isBaby);
        }
        Set<HorseFlag> horse = data.get(AbstractHorse.FLAGS);
        if (horse != null) {
            tame.set(horse.contains(HorseFlag.TAME));
        }
        Byte flags = data.get(TamableAnimal.FLAGS);
        if (flags != null) {
            tame.set((flags & TAME) != 0);
        }
    }
}
