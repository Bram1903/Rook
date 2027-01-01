/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.state.PossibleValues;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.inventory.MenuType;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class Menus implements PossibleValues<@Nullable OpenMenu> {

    private final Transactions transactions;
    private final SplitState<@Nullable OpenMenu> menu;
    private final SplitState<TriState> screen;

    private boolean wasOpen;

    public Menus(Transactions transactions) {
        this.transactions = transactions;
        this.menu = transactions.splitState(null);
        this.screen = transactions.splitState(TriState.UNKNOWN);
    }

    public TriState open() {
        return screen.common(open -> open);
    }

    public boolean seenOpen() {
        return screen.any(TriState::isTrue);
    }

    public boolean stayedOpen() {
        return wasOpen && open().isTrue();
    }

    public boolean wasOpen(int containerId) {
        return containerId == InventoryMenu.CONTAINER_ID || wasOpen;
    }

    public boolean mayHaveOpen(int containerId) {
        for (int index = 0; index < possibleCount(); index++) {
            OpenMenu open = possible(index);
            if ((open == null ? InventoryMenu.CONTAINER_ID : open.containerId()) == containerId) {
                return true;
            }
        }
        return false;
    }

    // ServerGamePacketListenerImpl.handleContainerClick leaves a click on any other alone
    public boolean openOnServer(int containerId) {
        OpenMenu newest = newest();
        return containerId == (newest == null ? InventoryMenu.CONTAINER_ID : newest.containerId());
    }

    // whether the id is of the player's own inventory and no other can be open
    public boolean certainlyOwn(int containerId) {
        return containerId == InventoryMenu.CONTAINER_ID && all(Objects::isNull);
    }

    @Override
    public int possibleCount() {
        return menu.possibleCount();
    }

    @Override
    public @Nullable OpenMenu possible(int index) {
        return menu.possible(index);
    }

    public @Nullable OpenMenu newest() {
        return menu.newest();
    }

    public @Nullable OpenMenu menu(int containerId) {
        OpenMenu newest = newest();
        if (newest != null && newest.containerId() == containerId) {
            return newest;
        }
        for (int index = 0; index < menu.possibleCount(); index++) {
            OpenMenu possible = menu.possible(index);
            if (possible != null && possible.containerId() == containerId) {
                return possible;
            }
        }
        return null;
    }

    public boolean mayBeOpen(MenuType type) {
        return any((expected, open) -> open != null && open.is(expected), type);
    }

    public @Nullable OpenMenu certain(int containerId) {
        OpenMenu open = menu.possible(0);
        return menu.possibleCount() == 1 && open != null && open.containerId() == containerId ? open : null;
    }

    public boolean mayBeMountMenu() {
        return any(open -> open != null && open.ofMount());
    }

    public TriState mountSlotEmpty(int number) {
        TriState empty = TriState.TRUE;
        for (int index = 0; index < menu.possibleCount(); index++) {
            OpenMenu open = menu.possible(index);
            if (open != null && open.ofMount()) {
                Slot slot = open.slot(number);
                empty = empty.and(slot == null ? TriState.UNKNOWN : slot.isEmpty());
            }
        }
        return empty;
    }

    public void tickEnd() {
        wasOpen = open().isTrue();
    }

    void opened(OpenMenu opened) {
        menu.set(opened);
        screen.set(TriState.TRUE);
    }

    void closed() {
        menu.set(null);
        screen.set(TriState.UNKNOWN);
        transactions.queueToPostPing(() -> wasOpen = false);
    }

    void closedByClient(int containerId) {
        OpenMenu closed = menu(containerId);
        if (closed != null) {
            closed.closedByClient();
        }
        menu.setByClient(null);
        screen.setByClient(TriState.FALSE);
        wasOpen = false;
    }

    public void clicked(@Nullable OpenMenu clicked) {
        menu.setByClient(clicked);
        screen.setByClient(TriState.TRUE);
    }

    void mayReopen() {
        screen.setByClient(TriState.UNKNOWN);
    }

    void screenReplaced() {
        screen.set(TriState.UNKNOWN);
    }
}
