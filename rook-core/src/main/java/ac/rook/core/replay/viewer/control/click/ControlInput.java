/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control.click;

import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.replay.viewer.control.Control;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.Punch;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;

import java.util.Optional;

public final class ControlInput {

    private final HeldButton right = new HeldButton();
    private final HeldButton left = new HeldButton();

    private int selected = Control.PAUSE.slot();

    public Optional<ControlClick> clickOf(ServerboundPacket packet) {
        return switch (packet) {
            case SetCarriedItem carried -> {
                selected = carried.slot();
                yield Optional.empty();
            }
            case ClientTickEnd _ -> {
                right.tickEnd();
                left.tickEnd();
                yield Optional.empty();
            }
            case UseItem _, UseItemOn _ -> click(right, true);
            case Interact interact when !Interact.Action.ATTACK.equals(interact.action()) -> click(right, true);
            // a client swings after it used or dropped something too
            case Swing _, Punch _ when !right.pressedThisTick() -> click(left, false);
            case PlayerAction action
            when PlayerActions.drops(action.action()) -> {
                right.press();
                yield Optional.empty();
            }
            default -> Optional.empty();
        };
    }

    private Optional<ControlClick> click(HeldButton button, boolean rightClick) {
        return button.press()
                ? Control.in(selected).map(control -> new ControlClick(control, rightClick))
                : Optional.empty();
    }
}
