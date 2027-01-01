/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.interact;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.input.Input;

public final class InteractSneak implements PacketCheck<Interact>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Interact", "Sneak", "Spoofed the sneak state of an interaction")
            .alertAt(1, 5)
            .banAt(10)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final int MIN_LOADED_TICKS = 2; // a new LocalPlayer holds no key until it ticked

    private int loadedTicks;

    @Override
    public PacketTypes<Interact> packetTypes() {
        return PacketTypes.of(Play.Serverbound.INTERACT);
    }

    @Override
    public void packet(RookPlayer player, Interact interact) {
        if (loadedTicks < MIN_LOADED_TICKS) {
            return;
        }
        boolean sneaks = interact.usingSecondaryAction();
        TriState held = player.keys().down(Input::shift);
        if (sneaks ? held.isFalse() : held.isTrue()) {
            flagAndMitigate(
                    player,
                    MitigationLadder.of(interact),
                    sneaks ? "sneaking without pressing the sneak key" : "not sneaking while pressing the sneak key");
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        loadedTicks = player.clientLoad().loaded().isTrue() ? loadedTicks + 1 : 0;
    }
}
