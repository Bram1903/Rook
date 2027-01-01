/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.click;

import ac.rook.core.player.replica.inventory.slot.ContainerSlots;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.inventory.ContainerInput;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// AbstractContainerScreen.quickCraftToSlots: the start of a drag, each slot it passed and its end, with no other click
// in between
final class Drag {

    static final int NONE = -1;

    @Getter
    private final List<SlotClick> passed = new ArrayList<>(0);

    private @Nullable ContainerSlots menu;
    private int containerId;
    private int type;
    private boolean active;

    boolean mayBeNext(ContainerClick packet) {
        boolean same = active && containerId == packet.containerId() && type == type(packet);
        return switch (step(packet)) {
            case NONE -> !active;
            case ScreenClick.QUICK_CRAFT_START -> !active;
            case ScreenClick.QUICK_CRAFT_SLOT -> same;
            default -> same && !passed.isEmpty();
        };
    }

    void follow(ContainerClick packet, SlotClick click) {
        int step = step(packet);
        if (step != ScreenClick.QUICK_CRAFT_SLOT || click.menu() != menu) { // AbstractContainerMenu.quickcraftStatus
            end();
            active = step == ScreenClick.QUICK_CRAFT_START;
            menu = click.menu();
            containerId = packet.containerId();
            type = type(packet);
        } else if (passed.stream().noneMatch(each -> each.clicked() == click.clicked())) {
            passed.add(click);
        }
    }

    void end() {
        passed.clear();
        menu = null;
        active = false;
    }

    static int step(ContainerClick packet) {
        boolean ofDrag = ContainerInput.QUICK_CRAFT.equals(packet.containerInput());
        return ofDrag ? packet.button() & ScreenClick.QUICK_CRAFT_PART : NONE;
    }

    static int type(ContainerClick packet) {
        return packet.button() >> ScreenClick.QUICK_CRAFT_TYPE_SHIFT;
    }
}
