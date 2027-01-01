/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.action;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

// Minecraft.handleKeybinds: the hand swap, the drops, then a release or the attacks, the uses and the picks, and the
// break last
public final class ActionOrder implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Action", "Order", "Attacked, used and broke in the wrong order")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private boolean dropped;
    private boolean attacked;
    private boolean used;
    private boolean picked;
    private boolean started;
    private boolean continued;
    private boolean released;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.ACTIONS;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        ActionType action = ActionType.of(packet);
        if (action == ActionType.NONE) {
            return;
        }
        String cause = cause(action);
        if (cause != null) {
            String details = action.name().toLowerCase(Locale.ROOT) + " after " + cause;
            flagAndMitigate(player, MitigationLadder.of(packet), details);
        }
        onAction(action);
    }

    private @Nullable String cause(ActionType action) {
        boolean clicks = action.attacks() || action.uses() || action == ActionType.PICK;
        if (continued && (clicks || action == ActionType.START_BREAK || action == ActionType.RELEASE)) {
            return "breaking";
        }
        if (released && clicks) {
            return "releasing an item";
        }
        if (action.attacks() && (used || picked)) {
            return used ? "using an item" : "picking a block";
        }
        if (action == ActionType.RELEASE && (attacked || used || picked || started)) {
            return attacked ? "attacking" : "interacting";
        }
        return action == ActionType.SWAP && dropped ? "dropping an item" : null;
    }

    private void onAction(ActionType action) {
        dropped |= action == ActionType.DROP;
        attacked |= action.attacks();
        used |= action.uses();
        picked |= action == ActionType.PICK;
        started |= action == ActionType.START_BREAK;
        continued |= action == ActionType.CONTINUE_BREAK;
        released |= action == ActionType.RELEASE;
    }

    @Override
    public void tickEnd(RookPlayer player) {
        dropped = false;
        attacked = false;
        used = false;
        picked = false;
        started = false;
        continued = false;
        released = false;
    }
}
