/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.dimensions;

import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.PolarBear;
import ac.rook.protocol.world.entity.data.field.animal.Sniffer;
import ac.rook.protocol.world.entity.data.field.animal.fish.Pufferfish;
import ac.rook.protocol.world.entity.data.field.animal.fish.Salmon;
import ac.rook.protocol.world.entity.data.field.decoration.ArmorStand;
import ac.rook.protocol.world.entity.data.field.decoration.ArmorStandFlag;
import ac.rook.protocol.world.entity.data.field.decoration.HangingEntity;
import ac.rook.protocol.world.entity.data.field.decoration.ItemFrame;
import ac.rook.protocol.world.entity.data.field.decoration.Painting;
import ac.rook.protocol.world.entity.data.field.entity.AreaEffectCloud;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.field.entity.Interaction;
import ac.rook.protocol.world.entity.data.field.living.AgeableMob;
import ac.rook.protocol.world.entity.data.field.monster.AbstractCubeMob;
import ac.rook.protocol.world.entity.data.field.monster.Phantom;
import ac.rook.protocol.world.entity.data.field.monster.Piglin;
import ac.rook.protocol.world.entity.data.field.monster.Shulker;
import ac.rook.protocol.world.entity.data.field.monster.Zoglin;
import ac.rook.protocol.world.entity.data.field.monster.Zombie;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantDefinition;
import org.jspecify.annotations.Nullable;

import java.util.Set;

final class DimensionsData {

    static final float STOOD_UP = 1.0F;
    static final float STOOD_DOWN = 0.0F;

    private DimensionsData() {}

    static DimensionsContext apply(DimensionsContext context, EntityData data, GameData gameData) {
        Set<ArmorStandFlag> flags = data.get(ArmorStand.CLIENT_FLAGS);
        return new DimensionsContext(
                or(data.get(Entity.POSE), context.pose()),
                flags != null ? flags.contains(ArmorStandFlag.SMALL) : baby(context, data),
                context.scale(),
                data.getIntOr(AbstractCubeMob.SIZE, context.size()),
                data.getIntOr(Phantom.SIZE, context.phantomSize()),
                flags != null ? flags.contains(ArmorStandFlag.MARKER) : context.marker(),
                data.getFloatOr(AreaEffectCloud.RADIUS, context.radius()),
                data.getFloatOr(Interaction.WIDTH, context.interactionWidth()),
                data.getFloatOr(Interaction.HEIGHT, context.interactionHeight()),
                context.interactionSized() || data.has(Interaction.WIDTH) || data.has(Interaction.HEIGHT),
                or(data.get(Pufferfish.PUFF_STATE), context.puffState()),
                or(data.get(Salmon.TYPE), context.salmonVariant()),
                or(data.get(Sniffer.STATE), context.snifferState()),
                or(data.get(HangingEntity.DIRECTION), context.direction()),
                painting(context, data, gameData, true),
                painting(context, data, gameData, false),
                data.has(ItemFrame.ITEM) ? data.get(ItemFrame.ITEM) : context.framedItem(),
                or(data.get(Shulker.ATTACH_FACE), context.attachFace()),
                peekAmount(context, data),
                context.passenger(),
                standingAnimationScale(context, data),
                context.poseTime());
    }

    private static <T> @Nullable T or(@Nullable T value, @Nullable T fallback) {
        return value != null ? value : fallback;
    }

    private static boolean baby(DimensionsContext context, EntityData data) {
        Boolean baby = or(
                or(data.get(AgeableMob.BABY), data.get(Zombie.BABY)), or(data.get(Piglin.BABY), data.get(Zoglin.BABY)));
        return baby != null ? baby : context.baby();
    }

    private static int painting(DimensionsContext context, EntityData data, GameData gameData, boolean width) {
        int before = width ? context.paintingWidth() : context.paintingHeight();
        Holder<PaintingVariant, PaintingVariantDefinition> holder = data.get(Painting.VARIANT);
        if (holder == null) {
            return before;
        }
        PaintingVariant variant = holder.entry();
        PaintingVariantDefinition definition = variant != null
                ? gameData.registry(Registries.PAINTING_VARIANT).definition(variant, Definitions.PAINTING_VARIANT)
                : holder.definition();
        if (definition == null) {
            return before;
        }
        return width ? definition.width() : definition.height();
    }

    // Shulker.updatePeekAmount
    private static float peekAmount(DimensionsContext context, EntityData data) {
        Byte peek = data.get(Shulker.PEEK);
        return peek == null ? context.peekAmount() : peek * 0.01F;
    }

    // PolarBear.tick
    private static float standingAnimationScale(DimensionsContext context, EntityData data) {
        Boolean standing = data.get(PolarBear.STANDING);
        if (standing == null) {
            return context.standingAnimationScale();
        }
        return standing ? STOOD_UP : STOOD_DOWN;
    }
}
