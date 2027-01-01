/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.ActionType;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.movement.input.HeldKeys;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

// only Minecraft.handleKeybinds opens the player's own inventory. It lets go of every key first, so an item in use is
// released, a dig is aborted, and what comes behind it in the tick cannot happen
public final class InventoryEarly implements PacketCheck<ServerboundPacket>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Early", "Clicked an inventory without time to open it")
            .alertAt(1, 5)
            .banAt(10);

    private boolean closed;
    private @Nullable ActionType lastAction;
    private @Nullable ActionType action;
    private boolean usingBefore;
    private boolean useChanged;
    private boolean dug;
    private boolean open;

    @Override
    public PacketTypes<ServerboundPacket> packetTypes() {
        return PacketTypes.of(
                Play.Serverbound.ATTACK,
                Play.Serverbound.INTERACT,
                Play.Serverbound.USE_ITEM,
                Play.Serverbound.USE_ITEM_ON,
                Play.Serverbound.PLAYER_ACTION,
                Play.Serverbound.PICK_ITEM_FROM_BLOCK,
                Play.Serverbound.PICK_ITEM_FROM_ENTITY,
                Play.Serverbound.CONTAINER_CLICK,
                Play.Serverbound.CONTAINER_CLOSE);
    }

    @Override
    public void packet(RookPlayer player, ServerboundPacket packet) {
        if (packet instanceof ContainerClick click) {
            clicked(player, click);
            return;
        }
        open = false;
        if (packet instanceof ServerboundContainerClose) {
            return;
        }
        ActionType type = ActionType.of(packet);
        useChanged |= type == ActionType.USE || type == ActionType.RELEASE;
        if (cannotFollowOpening(player, type)) {
            action = type;
        }
    }

    // InventoryMove flags a click with the movement keys down
    private void clicked(RookPlayer player, ContainerClick click) {
        boolean own = player.inventory().menus().certainlyOwn(click.containerId());
        if (closed && own && !player.keys().movementKeyDown()) {
            flagAndMitigate(player, MitigationLadder.INVENTORY, details());
        }
        open |= own && !closed;
    }

    private String details() {
        if (lastAction != null) {
            return "right after " + lastAction.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
        return dug ? "while breaking a block" : "while using an item";
    }

    // from 1.21.9 ToggleKeyMapping.release keeps the clicks of the attack and use keys that wait for the tick
    private static boolean cannotFollowOpening(RookPlayer player, ActionType type) {
        return switch (type) {
            case SWAP, DROP, PICK, CONTINUE_BREAK -> true;
            case ATTACK, INTERACT, PLACE, USE, START_BREAK ->
                player.user().protocol().isBefore(Release.V1_21_9);
            default -> false;
        };
    }

    @Override
    public void tickEnd(RookPlayer player) {
        boolean using = player.inventory().usingItem().certainlyUsing();
        boolean usedOn = using && usingBefore && !useChanged;
        boolean moved = player.keys().movementKeyDown() && HeldKeys.certain(player);
        open &= player.dig().actions().breakingSwings() == 0;
        dug = !open && digsOn(player);
        closed = action != null || moved || dug || closed && usedOn;
        lastAction = action;
        usingBefore = using;
        useChanged = false;
        action = null;
    }

    // Minecraft.continueAttack, which stops no dig with a piercing weapon in the hand, an item in use or a screen open
    private static boolean digsOn(RookPlayer player) {
        Inventory inventory = player.inventory();
        return player.dig().certainlyRunsThroughTick()
                && player.clientLoad().loaded().isTrue()
                && inventory.usingItem().using().isFalse()
                && inventory.selectedPierces().isFalse();
    }
}
