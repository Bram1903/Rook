/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands.swing;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PacketGroups;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.UnsentSwing;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.jspecify.annotations.Nullable;

// Minecraft.startUseItem, which swings right behind a click on a block that did something
public final class SwingClick implements PacketCheck<ServerboundPacket>, PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Swing", "Click", "Clicked a block with the wrong swing")
            .alertAt(3, 10)
            .gradualMitigations()
            .withoutLastingMitigations();

    private @Nullable InteractionHand clicked;
    private TriState swings = TriState.UNKNOWN;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketGroups.GAME_THREAD;
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (clicked != null) {
            boolean swung = packet instanceof Swing swing && clicked.equals(swing.hand());
            if (swung ? swings.isFalse() : swings.isTrue()) {
                String after = packet.type().identifier().path();
                String details = swung ? "swung without placing a block" : after + " instead of a swing after clicking";
                flagAndMitigate(player, MitigationLadder.PLACE, details);
            }
        }
        clicked = null;
        if (packet instanceof UseItemOn use) {
            swings = swings(player, use);
            clicked = swings.isUnknown() ? null : use.hand();
        }
    }

    @Override
    public void pong(RookPlayer player, Pong packet) {
        packet(player, packet);
    }

    private static TriState swings(RookPlayer player, UseItemOn use) {
        TriState swings = player.blockHits().newest().swings();
        boolean unexpected = swings.isFalse() && mayBreak(player, use) || UnsentSwing.possible(player);
        return unexpected ? TriState.UNKNOWN : swings;
    }

    // MultiPlayerGameMode.continueDestroyBlock swings right behind the click as well
    private static boolean mayBreak(RookPlayer player, UseItemOn use) {
        return player.dig().unsent().mayBeOn(use.x(), use.y(), use.z())
                || player.dig().mayBeInDelay()
                || player.mayBeCreative();
    }
}
