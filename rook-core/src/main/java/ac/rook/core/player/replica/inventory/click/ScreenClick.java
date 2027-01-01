/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.inventory.ContainerInput;

import java.util.Locale;

public final class ScreenClick {

    private static final int MOUSE_BUTTONS = 9; // InputConstants.MOUSE_BUTTON_8, GLFW_MOUSE_BUTTON_LAST before 26.3
    private static final int LEFT_BUTTON = 0; // AbstractContainerScreen.handleDoublePress
    private static final int THROW_STACK = 1; // AbstractContainerScreen.keyPressed with control down
    static final int QUICK_CRAFT_PART = 0b11; // AbstractContainerMenu.getQuickcraftMask
    static final int QUICK_CRAFT_TYPE_SHIFT = 2; // AbstractContainerMenu.getQuickcraftMask
    static final int QUICK_CRAFT_START = 0; // AbstractContainerMenu.QUICKCRAFT_HEADER_START
    static final int QUICK_CRAFT_SLOT = 1; // AbstractContainerMenu.QUICKCRAFT_HEADER_CONTINUE
    static final int QUICK_CRAFT_END = 2; // AbstractContainerMenu.QUICKCRAFT_HEADER_END
    static final int QUICK_CRAFT_CLONE = 2; // AbstractContainerMenu.QUICKCRAFT_TYPE_CLONE

    private ScreenClick() {}

    public static TriState sendable(ContainerClick click) {
        ContainerInput input = click.containerInput();
        ClickTarget target = ClickTarget.of(click.slot());
        if (input == null || target == ClickTarget.IMPOSSIBLE) {
            return TriState.UNKNOWN;
        }
        return TriState.of(sendable(click, input, target));
    }

    // AbstractContainerMenu.doClick
    public static boolean mayThrow(ContainerClick click) {
        ContainerInput input = click.containerInput();
        return ContainerInput.THROW.equals(input)
                || ContainerInput.PICKUP.equals(input) && ClickTarget.of(click.slot()) == ClickTarget.OUTSIDE_SCREEN;
    }

    public static String details(ContainerClick click) {
        ContainerInput input = click.containerInput();
        String kind = input == null ? "unknown" : input.toString().replace('_', ' ');
        String carrying = click.carriedItem().isEmpty() ? "" : " carrying an item";
        return String.format(
                Locale.ROOT, "%s with button %d on slot %d%s", kind, click.button(), click.slot(), carrying);
    }

    private static boolean sendable(ContainerClick click, ContainerInput input, ClickTarget target) {
        int button = click.button();
        if (target != ClickTarget.SLOT
                && clicksOneSlot(input)
                && !click.changedSlots().isEmpty()) {
            return false;
        }
        if (ContainerInput.SWAP.equals(input)) {
            return target == ClickTarget.SLOT
                    && swapButton(button)
                    && click.carriedItem().isEmpty();
        }
        if (ContainerInput.THROW.equals(input)) {
            return button >= 0 && button <= THROW_STACK && target != ClickTarget.EMPTY_SPACE;
        }
        if (ContainerInput.PICKUP_ALL.equals(input)) {
            return button == LEFT_BUTTON && target == ClickTarget.SLOT;
        }
        if (ContainerInput.QUICK_CRAFT.equals(input)) {
            return quickCraft(button, target);
        }
        if (ContainerInput.QUICK_MOVE.equals(input)) {
            return mouseButton(button) && target != ClickTarget.OUTSIDE_SCREEN;
        }
        return mouseButton(button);
    }

    // AbstractContainerMenu.doClick, which outside a slot only drops what the cursor carries
    private static boolean clicksOneSlot(ContainerInput input) {
        return ContainerInput.PICKUP.equals(input) || ContainerInput.THROW.equals(input);
    }

    private static boolean swapButton(int button) {
        return InventoryIndex.isHotbarSlot(button) || button == InventoryIndex.OFF_HAND;
    }

    private static boolean mouseButton(int button) {
        return button >= 0 && button < MOUSE_BUTTONS;
    }

    private static boolean quickCraft(int button, ClickTarget target) {
        int header = button & QUICK_CRAFT_PART;
        int type = button >> QUICK_CRAFT_TYPE_SHIFT & QUICK_CRAFT_PART;
        boolean oneMask = (header | type << QUICK_CRAFT_TYPE_SHIFT) == button;
        if (!oneMask || header > QUICK_CRAFT_END || type > QUICK_CRAFT_CLONE) {
            return false;
        }
        return header == QUICK_CRAFT_SLOT ? target == ClickTarget.SLOT : target == ClickTarget.OUTSIDE_SCREEN;
    }
}
