/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenSignEditor;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ServerboundSignUpdate;
import ac.rook.protocol.world.block.entity.SignTextSlot;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

// the sign editors the server opened, each of which AbstractSignEditScreen.removed closes once
public final class SignEditors {

    private static final int MAX_EDITORS = 64;

    private final Deque<Editor> opened = new ArrayDeque<>();
    // the screen of the server before, behind a proxy, sends its update until this server's join is handled
    private final SplitState<Boolean> joined;

    @Getter
    private TriState wasOpen = TriState.TRUE;

    public SignEditors(Transactions transactions) {
        this.joined = transactions.splitState(false);
    }

    public void login(AfterContext context) {
        if (!context.cancelled()) {
            joined.set(true);
        }
    }

    public void open(OpenSignEditor packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        if (opened.size() == MAX_EDITORS) {
            opened.removeFirst();
        }
        opened.addLast(new Editor(packet.x(), packet.y(), packet.z(), packet.slot()));
    }

    public void update(ServerboundSignUpdate packet) {
        boolean removed = opened.remove(new Editor(packet.x(), packet.y(), packet.z(), packet.slot()));
        wasOpen = removed ? TriState.TRUE : joined.is(true).isTrue() ? TriState.FALSE : TriState.UNKNOWN;
    }

    private record Editor(int x, int y, int z, @Nullable SignTextSlot slot) {}
}
