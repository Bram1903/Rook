/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.player.replica.vehicle.mount.state.MountState;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.living.Mob;
import ac.rook.protocol.world.entity.data.field.living.MobFlag;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Set;

@Getter
public final class Mount {

    private final EntityType type;
    private final MountAttributes attributes;
    private final MountState state;
    private final MountEquipment equipment;
    private final SplitState<Boolean> noAi;
    private final StoredJump storedJump = new StoredJump();

    @Getter(AccessLevel.NONE)
    private final Transactions transactions;

    @Getter(AccessLevel.NONE)
    private @Nullable Effects effects;

    Mount(
            EntityType type,
            MountAttributes attributes,
            MountState state,
            MountEquipment equipment,
            Transactions transactions) {
        this.type = type;
        this.attributes = attributes;
        this.state = state;
        this.equipment = equipment;
        this.noAi = transactions.splitState(false);
        this.transactions = transactions;
    }

    // LivingEntity.getControllingPassenger, but for the rod
    public boolean steerableOnServer() {
        return state.steeredBySaddle()
                ? equipment.saddledOnServer()
                : equipment.bodyArmorOnServer() && !state.stationaryOnServer();
    }

    public boolean unsteerableOnServer() {
        return state.steeredBySaddle()
                ? equipment.unsaddledOnServer()
                : !equipment.bodyArmorOnServer() || state.stationaryOnServer();
    }

    public TriState lacksSaddle() {
        return state.steeredBySaddle() ? equipment.saddled().not() : TriState.FALSE;
    }

    public TriState lacksHarness() {
        return state.steeredBySaddle()
                ? TriState.FALSE
                : equipment.wearsBodyArmor().not();
    }

    public TriState onStillTimeout() {
        return state.onStillTimeout();
    }

    void update(EntityData data) {
        state.update(data);
        equipment.updateSlot(data);
        attributes.frost().update(data);
        Set<MobFlag> flags = data.get(Mob.MOB_FLAGS);
        if (flags != null) {
            noAi.set(flags.contains(MobFlag.NO_AI));
        }
    }

    public Effects effects() {
        if (effects == null) {
            effects = new Effects(transactions);
        }
        return effects;
    }
}
