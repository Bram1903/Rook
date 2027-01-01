/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.animal.AbstractNautilus;
import lombok.Getter;

import java.util.Set;

@Getter
public final class NautilusState implements MountState {

    public static final Set<EntityType> TYPES = Set.of(EntityType.NAUTILUS, EntityType.ZOMBIE_NAUTILUS);

    public static final int DASH_COOLDOWN_TICKS = 40; // AbstractNautilus.DASH_COOLDOWN_TICKS

    private final SplitState<Boolean> dashing;
    private final DashCooldown dashCooldown;

    public NautilusState(Transactions transactions, ClientTicks ticks) {
        this.dashing = transactions.splitState(false);
        this.dashCooldown = new DashCooldown(DASH_COOLDOWN_TICKS, transactions, ticks);
    }

    @Override
    public void update(EntityData data) {
        Boolean dash = data.get(AbstractNautilus.DASH);
        if (dash != null) {
            dashing.set(dash);
            dashCooldown.dashWritten(dash);
        }
    }
}
