/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow.crystal;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.IgnoredEntities;
import ac.rook.core.player.action.aim.pick.PickRules;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.ItemType;

// PastKeptCrystal of Marlow's Crystal Optimizer: the two clicks that go past a hidden crystal, an attack to another end
// crystal and an end crystal placed on its base. Every other click meets the hidden one
public final class CrystalAim implements PickRules {

    private final RookPlayer player;
    private final HiddenCrystals crystals;

    public CrystalAim(RookPlayer player) {
        this.player = player;
        this.crystals = player.hiddenCrystals();
    }

    @Override
    public IgnoredEntities attack(TrackedEntity target, long tick) {
        boolean another = EntityType.END_CRYSTAL.equals(target.type())
                && !crystals.hides(target.id(), tick).isTrue();
        return another ? crystals.at(tick) : IgnoredEntities.NONE;
    }

    @Override
    public IgnoredEntities use(UseItemOn packet, long tick) {
        IgnoredEntities hidden = crystals.at(tick);
        return hidden != IgnoredEntities.NONE && placesCrystal(packet) ? hidden : IgnoredEntities.NONE;
    }

    @Override
    public boolean mayIgnore(int entityId, long tick) {
        return crystals.hides(entityId, tick).canBeTrue();
    }

    @Override
    public boolean mayTargetBoth(int entityId, int otherId, long tick) {
        TriState hidden = crystals.hides(entityId, tick).or(crystals.hides(otherId, tick));
        return hidden.canBeTrue() && isCrystal(entityId) && isCrystal(otherId);
    }

    private boolean isCrystal(int entityId) {
        TrackedEntity entity = player.entities().entityOrRemoving(entityId);
        return entity != null && EntityType.END_CRYSTAL.equals(entity.type());
    }

    // EndCrystalItem.useOn
    private boolean placesCrystal(UseItemOn packet) {
        return player.inventory()
                        .itemInHand(packet.hand())
                        .isHolding(ItemType.END_CRYSTAL)
                        .canBeTrue()
                && player.world()
                        .block(packet.x(), packet.y(), packet.z())
                        .matches(CrystalAim::isBase)
                        .canBeTrue()
                && player.world()
                        .block(packet.x(), packet.y() + 1, packet.z())
                        .matches(BlockState::isAir)
                        .canBeTrue();
    }

    private static boolean isBase(BlockState state) {
        return BlockType.OBSIDIAN.equals(state.type()) || BlockType.BEDROCK.equals(state.type());
    }
}
