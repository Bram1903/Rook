/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.vehicle.mount.state.boost.Boost;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.field.monster.Strider;
import ac.rook.protocol.world.item.ItemType;
import lombok.Getter;

@Getter
public final class StriderState implements MountState {

    private final Boost boost;
    private final SplitState<Boolean> suffocating;

    public StriderState(Transactions transactions, ClientTicks ticks, Protocol protocol) {
        this.boost = new Boost(transactions, ticks, protocol);
        this.suffocating = transactions.splitState(false);
    }

    @Override
    public void update(EntityData data) {
        boost.update(data, Strider.BOOST_TIME);
        Boolean cold = data.get(Strider.SUFFOCATING);
        if (cold != null) {
            suffocating.set(cold);
        }
    }

    @Override
    public ItemType steeredWith() {
        return ItemType.WARPED_FUNGUS_ON_A_STICK;
    }
}
