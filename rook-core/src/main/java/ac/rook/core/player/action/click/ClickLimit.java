/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.click;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.replica.inventory.menu.Menus;
import ac.rook.core.player.replica.inventory.menu.OpenMenu;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.inventory.ContainerInput;

public final class ClickLimit {

    private static final int NO_STEP = -1;
    private static final int DRAG_HEADER = 3; // AbstractContainerMenu.getQuickcraftHeader
    private static final ButtonLimit OPENED_MENU = new ButtonLimit(0, 2); // a swap takes two clicks
    private static final int HELD_TICKS = Dig.DESTROY_DELAY + 1; // the delay and the tick itself

    private final RookPlayer player;
    private final ConfigHolder config;
    private final MouseButton left;
    private final MouseButton right;
    private final MouseButton openedMenu;
    private long tickEndedAt;
    private boolean digStarted;
    private int step = NO_STEP;
    private boolean useCancelled;
    private int ticksSinceDig = HELD_TICKS;

    public ClickLimit(RookPlayer player, ConfigHolder config) {
        this.player = player;
        this.config = config;
        this.left = new MouseButton(player, "left button");
        this.right = new MouseButton(player, "right button");
        this.openedMenu = new MouseButton(player, "opened menu");
    }

    public boolean cancelsAttack(long nanos) {
        left.clicked(1);
        return cancels(left, clicks().left(), MitigationType.ATTACK, nanos);
    }

    private boolean cancels(MouseButton button, ButtonLimit limit, MitigationType type, long nanos) {
        return clicks().enabled() && player.recording().mitigates() && button.cancels(limit, type, nanos);
    }

    private ClickConfig clicks() {
        return config.current().clicks();
    }

    // Minecraft.continueAttack: a held button starts at most one block a tick
    public boolean cancelsDigStart(long nanos) {
        if (!digStarted) {
            digStarted = true;
            boolean mayBeHeld = ticksSinceDig <= HELD_TICKS;
            left.clicked(mayBeHeld ? 0 : 1);
            ticksSinceDig = 0;
            return false;
        }
        return cancels(left, clicks().left(), MitigationType.BLOCK_BREAK, nanos);
    }

    // Minecraft.startUseItem: one click goes through the steps for the main hand, then for the off hand
    public boolean cancelsUse(UseStep use, InteractionHand hand, long nanos) {
        int next = use.ordinal() + (InteractionHand.OFF_HAND.equals(hand) ? UseStep.COUNT : 0);
        if (next <= step || step == NO_STEP) {
            right.clicked(1);
            useCancelled = cancels(right, clicks().right(), use.mitigation(), nanos);
        }
        step = next;
        return useCancelled;
    }

    // ClientPacketListener.handleOpenScreen puts the screen up between two ticks
    public boolean cancelsMenuClick(ContainerClick click, long nanos) {
        Menus menus = player.inventory().menus();
        if (menus.wasOpen(click.containerId()) || goesOnDragging(click)) {
            return false;
        }
        OpenMenu open = menus.menu(click.containerId());
        long opened = open == null ? 0 : nanos - open.sentNanos();
        ButtonLimit limit = OPENED_MENU.after(Math.min(opened, hungFor(nanos)));
        return cancels(openedMenu, limit, MitigationType.INVENTORY_CLICK, nanos);
    }

    // how long the client has ended no tick, beside the one it is in
    private long hungFor(long nanos) {
        return Math.max(0, nanos - tickEndedAt - player.ticks().rate().maxInterval());
    }

    // AbstractContainerScreen.quickCraftToSlots sends one drag as a start, each slot and an end
    private static boolean goesOnDragging(ContainerClick click) {
        return ContainerInput.QUICK_CRAFT.equals(click.containerInput()) && (click.button() & DRAG_HEADER) != 0;
    }

    public void tickEnd(long nanos) {
        tickEndedAt = nanos;
        long tickNanos = player.ticks().rate().maxInterval(); // a slower /tick rate has more clicks in each tick
        ticksSinceDig++;
        if (!player.dig().runsThroughTick()) {
            left.clicked(player.tickOrder().emptySwings().count());
        }
        left.tickEnd(clicks().left(), tickNanos);
        right.tickEnd(clicks().right(), tickNanos);
        openedMenu.tickEnd(OPENED_MENU, tickNanos);
        digStarted = false;
        step = NO_STEP;
        useCancelled = false;
    }

    public int leftPerSecond() {
        return left.perSecond();
    }

    public int rightPerSecond() {
        return right.perSecond();
    }
}
