/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.inventory.Cooldown;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.use.UseCooldown;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

public final class ItemCooldowns {

    private final Transactions transactions;
    private final Map<Identifier, SplitState<Boolean>> cooling = new HashMap<>();

    @Getter
    private TriState usedOnCooldown = TriState.UNKNOWN;

    public ItemCooldowns(Transactions transactions) {
        this.transactions = transactions;
    }

    public TriState isOnCooldown(ItemStack stack) {
        SplitState<Boolean> group = cooling.get(group(stack));
        return group == null || group.is(true).isFalse() ? TriState.FALSE : TriState.UNKNOWN;
    }

    // ItemStack.applyAfterUseComponentSideEffects, a round trip ahead of the server's packet
    public void used(SlotContents used) {
        usedOnCooldown = TriState.FALSE;
        for (int index = 0; index < used.possibleCount(); index++) {
            usedOnCooldown = usedOnCooldown.or(isOnCooldown(used.possible(index)));
        }
        for (int index = 0; index < used.possibleCount(); index++) {
            ItemStack stack = used.possible(index);
            if (stack.has(DataComponentType.USE_COOLDOWN)) {
                group(group(stack)).setByClient(true);
            }
        }
    }

    // ItemCooldowns.getCooldownGroup
    private static Identifier group(ItemStack stack) {
        UseCooldown cooldown = stack.get(DataComponentType.USE_COOLDOWN);
        Identifier group = cooldown == null ? null : cooldown.cooldownGroup();
        return group == null ? stack.type().identifier() : group;
    }

    public void newPlayer(AfterContext context) {
        if (!context.cancelled()) {
            cooling.values().forEach(group -> group.set(false));
        }
    }

    // the server ends a cooldown with a packet too, so the client's count is not followed
    public void cooldown(Cooldown packet, AfterContext context) {
        Identifier group = packet.cooldownGroup();
        if (!context.cancelled() && group != null) {
            group(group).set(packet.duration() > 0);
        }
    }

    private SplitState<Boolean> group(Identifier group) {
        return cooling.computeIfAbsent(group, _ -> transactions.splitState(false));
    }
}
