/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.core.player.action.block.dig.UnsentBreak;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class EmptySwings {

    @Getter
    private int count;

    private int underScreen;
    private int serverSwings;

    @Getter
    private boolean afterAttack;

    private @Nullable BlockPosition placed;
    private ActionType last = ActionType.NONE;
    private boolean attacked;
    private boolean screenUsed;
    // LivingEntity.drop swings for an item a screen or a bundle throws out, so a tick with a click has none
    public int underScreen() {
        return screenUsed ? 0 : underScreen;
    }

    void onPacket(ServerboundPacket packet, boolean screenOpen) {
        if (dropsFromScreen(packet)) {
            screenUsed = true;
            count = 0;
            return;
        }
        ActionType action = ActionType.of(packet);
        if (action != ActionType.NONE) {
            last = action;
            attacked |= action == ActionType.ATTACK;
            placed = packet instanceof UseItemOn place ? new BlockPosition(place.x(), place.y(), place.z()) : placed;
        } else if (serverSwings == 0 && (packet instanceof Punch || swingsMainHand(packet))) {
            underScreen += screenOpen ? 1 : 0;
            swung(packet instanceof Punch);
        }
    }

    // from 26.3 a use and a drop send no punch
    private void swung(boolean punched) {
        boolean bare = last == ActionType.NONE || punched && !punches(last);
        last = ActionType.NONE;
        if (bare && !screenUsed) {
            count++;
            afterAttack |= attacked;
        }
    }

    // ClientPacketListener.handleAnimate swings the player's own hand, which sends a punch
    public void serverSwings(int change) {
        serverSwings += change;
    }

    // Minecraft.handleKeybinds clicks the block it breaks, before Minecraft.continueAttack stops it
    public void abort() {
        if (placed == null) {
            count = 0;
        }
    }

    void tickEnd() {
        count = 0;
        underScreen = 0;
        afterAttack = false;
        placed = null;
        attacked = false;
        screenUsed = false;
        last = ActionType.NONE;
    }

    public boolean withPlacement() {
        return placed != null && count > 0;
    }

    // MultiPlayerGameMode.continueDestroyBlock swings once at the block that was clicked, and sends nothing for the
    // last one it started
    public boolean mayBreakOn(UnsentBreak unsent) {
        return count == 1 && placed != null && unsent.mayBeOn(placed.x(), placed.y(), placed.z());
    }

    // LivingEntity.drop swings for each item a screen throws out, ahead of the screen's own packet
    private static boolean dropsFromScreen(ServerboundPacket packet) {
        return packet instanceof ContainerClick || packet instanceof SetCreativeModeSlot;
    }

    private static boolean swingsMainHand(ServerboundPacket packet) {
        return packet instanceof Swing swing && InteractionHand.MAIN_HAND.equals(swing.hand());
    }

    private static boolean punches(ActionType action) {
        return action == ActionType.ATTACK || action == ActionType.START_BREAK || action == ActionType.CONTINUE_BREAK;
    }
}
