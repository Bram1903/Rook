/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import ac.rook.core.check.violation.Violations;
import ac.rook.core.mitigation.running.MitigationProcessor;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromBlock;
import ac.rook.protocol.packet.play.serverbound.inventory.PickItemFromEntity;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.ContainerButtonClick;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.SelectTrade;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;

public enum MitigationLadder {
    HIT,
    ATTACK,
    COMBAT,
    INTERACT,
    ITEM_USE,
    SLOT,
    SPRINT,
    INVENTORY,
    BREAK,
    PLACE,
    GLIDE,
    MOVEMENT,
    GROUND,
    TICK,
    SETBACK,
    PACKET,
    NONE;

    private static final int MAX_SHORT_LEVEL = 2;
    private static final int MAX_LOW_LEVEL = 2;
    private static final int MAX_MIDDLE_LEVEL = 5;

    public static MitigationLadder of(ServerboundPacket packet) {
        return switch (packet) {
            case Attack _ -> ATTACK;
            case Interact interact -> Interact.Action.ATTACK.equals(interact.action()) ? ATTACK : INTERACT;
            case UseItem _ -> ITEM_USE;
            case UseItemOn _ -> PLACE;
            case SetCarriedItem _ -> SLOT;
            case PlayerAction action -> of(action.action());
            case PlayerCommand command -> of(command.action());
            case ContainerClick _,
                    ContainerButtonClick _,
                    SelectTrade _,
                    ServerboundContainerClose _,
                    SetCreativeModeSlot _,
                    PickItemFromBlock _,
                    PickItemFromEntity _ -> INVENTORY;
            default -> NONE;
        };
    }

    private static MitigationLadder of(PlayerAction.Action action) {
        if (PlayerAction.Action.STAB.equals(action)) {
            return ATTACK;
        }
        if (PlayerAction.Action.RELEASE_USE_ITEM.equals(action)) {
            return ITEM_USE;
        }
        if (PlayerActions.drops(action) || PlayerAction.Action.SWAP_ITEM_WITH_OFFHAND.equals(action)) {
            return INVENTORY;
        }
        if (PlayerActions.digs(action)) {
            return BREAK;
        }
        return NONE;
    }

    private static MitigationLadder of(PlayerCommand.Action action) {
        if (PlayerCommand.Action.START_SPRINTING.equals(action) || PlayerCommand.Action.STOP_SPRINTING.equals(action)) {
            return SPRINT;
        }
        return PlayerCommand.Action.OPEN_INVENTORY.equals(action) ? INVENTORY : NONE;
    }

    public void climb(RookPlayer player, int level) {
        if (level == Violations.NOT_FLAGGED) {
            return;
        }
        MitigationProcessor mitigations = player.mitigations();
        switch (this) {
            case HIT -> hit(mitigations, level);
            case ATTACK -> attack(mitigations, level);
            case COMBAT -> combat(mitigations, level);
            case INTERACT -> mitigate(mitigations, level, Mitigation.INTERACT_SHORT, Mitigation.INTERACT_LONG);
            case ITEM_USE -> mitigate(mitigations, level, Mitigation.ITEM_USE_SHORT, Mitigation.ITEM_USE_LONG);
            case SLOT -> mitigate(mitigations, level, Mitigation.SLOT_SHORT, Mitigation.SLOT_LONG);
            case SPRINT -> mitigate(mitigations, level, Mitigation.SPRINT_SHORT, Mitigation.SPRINT_LONG);
            case INVENTORY ->
                mitigate(mitigations, level, Mitigation.INVENTORY_CLICK_SHORT, Mitigation.INVENTORY_CLICK_LONG);
            case BREAK -> mitigate(mitigations, level, Mitigation.BLOCK_BREAK_SHORT, Mitigation.BLOCK_BREAK_LONG);
            case PLACE -> mitigate(mitigations, level, Mitigation.BLOCK_PLACE_SHORT, Mitigation.BLOCK_PLACE_LONG);
            case GLIDE -> mitigate(mitigations, level, Mitigation.GLIDE_SHORT, Mitigation.GLIDE_LONG);
            case MOVEMENT -> {
                mitigations.mitigate(Mitigation.MOVE_CANCELLED);
                setback(player, level);
            }
            case GROUND -> ground(mitigations, level);
            case TICK -> tick(mitigations, level);
            case SETBACK -> setback(player, level);
            case PACKET -> mitigations.mitigate(Mitigation.PACKET_CANCELLED);
            case NONE -> {}
        }
    }

    // who hits what a player cannot goes on with it, and most of the hits between two flags are not flagged
    private static void hit(MitigationProcessor mitigations, int level) {
        attack(mitigations, level);
        if (level > MAX_MIDDLE_LEVEL) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG_STRONG);
            mitigations.mitigate(Mitigation.ATTACK_REACH_LONG);
            mitigations.mitigate(Mitigation.DEFENSE_LONG_STRONG);
            mitigations.mitigate(Mitigation.SHIELD_LONG);
        } else if (level > MAX_LOW_LEVEL) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG);
            mitigations.mitigate(Mitigation.DEFENSE_LONG);
        }
    }

    // for the checks a bad connection can trigger, so a single flag costs nothing
    private static void combat(MitigationProcessor mitigations, int level) {
        if (level > 1) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG_STRONG);
            mitigations.mitigate(Mitigation.ATTACK_REACH_LONG);
        }
    }

    private static void attack(MitigationProcessor mitigations, int level) {
        mitigations.mitigate(Mitigation.ATTACK_CANCELLED);
        if (level <= MAX_LOW_LEVEL) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_SHORT);
            return;
        }
        mitigations.mitigate(Mitigation.ATTACK_DAMAGE_SHORT_STRONG);
        if (level > MAX_MIDDLE_LEVEL) {
            mitigations.mitigate(Mitigation.ATTACK_SHORT);
        }
    }

    // a vehicle put back is steered on from there at once, so who keeps flagging gets out
    private static void setback(RookPlayer player, int level) {
        MitigationProcessor mitigations = player.mitigations();
        mitigations.mitigate(Mitigation.SETBACK);
        if (!mitigations.setbacks().inVehicle()) {
            return;
        }
        int vehicleLevel = player.violations().vehicleLevel(player.checks().nanos());
        int max = Math.max(level, vehicleLevel);
        if (max > MAX_SHORT_LEVEL) {
            mitigations.mitigate(max > MAX_MIDDLE_LEVEL ? Mitigation.RIDE_LONG : Mitigation.RIDE_SHORT);
        }
    }

    private static void ground(MitigationProcessor mitigations, int level) {
        mitigations.mitigate(Mitigation.GROUND_CLEARED);
        mitigations.mitigate(Mitigation.SETBACK);
        mitigate(mitigations, level, Mitigation.ITEM_USE_SHORT, Mitigation.ITEM_USE_LONG);
        mitigate(mitigations, level, Mitigation.BLOCK_PLACE_SHORT, Mitigation.BLOCK_PLACE_LONG);
        mitigate(mitigations, level, Mitigation.BLOCK_BREAK_SHORT, Mitigation.BLOCK_BREAK_LONG);
        regeneration(mitigations, level);
    }

    private static void tick(MitigationProcessor mitigations, int level) {
        mitigations.mitigate(Mitigation.SETBACK);
        mitigate(mitigations, level, Mitigation.TICK_SHORT, Mitigation.TICK_LONG);
        mitigate(mitigations, level, Mitigation.ITEM_USE_SHORT, Mitigation.ITEM_USE_LONG);
        if (level > MAX_SHORT_LEVEL) {
            regeneration(mitigations, level);
            boolean high = level > MAX_MIDDLE_LEVEL;
            mitigations.mitigate(high ? Mitigation.ATTACK_DAMAGE_SHORT_STRONG : Mitigation.ATTACK_DAMAGE_SHORT);
        }
    }

    private static void regeneration(MitigationProcessor mitigations, int level) {
        boolean high = level > MAX_MIDDLE_LEVEL;
        mitigations.mitigate(high ? Mitigation.REGENERATION_LONG : Mitigation.REGENERATION_SHORT);
    }

    private static void mitigate(MitigationProcessor mitigations, int level, Mitigation shorter, Mitigation longer) {
        mitigations.mitigate(level <= MAX_SHORT_LEVEL ? shorter : longer);
    }
}
