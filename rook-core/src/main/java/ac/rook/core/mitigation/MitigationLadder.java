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

    private static final int RIDE_LEVEL = 3;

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
        MitigationStage stage = mitigations.stage(level);
        switch (this) {
            case HIT -> hit(mitigations, stage);
            case ATTACK -> attack(mitigations, stage);
            case COMBAT -> combat(mitigations, stage);
            case INTERACT ->
                mitigate(
                        mitigations,
                        stage,
                        Mitigation.INTERACT_SHORT,
                        Mitigation.INTERACT_LONG,
                        Mitigation.INTERACT_LONGEST);
            case ITEM_USE -> itemUse(mitigations, stage);
            case SLOT ->
                mitigate(mitigations, stage, Mitigation.SLOT_SHORT, Mitigation.SLOT_LONG, Mitigation.SLOT_LONGEST);
            case SPRINT ->
                mitigate(
                        mitigations,
                        stage,
                        Mitigation.SPRINT_CANCELLED,
                        Mitigation.SPRINT_SHORT,
                        Mitigation.SPRINT_LONG);
            case INVENTORY -> inventory(mitigations, stage);
            case BREAK -> blockBreak(mitigations, stage);
            case PLACE -> blockPlace(mitigations, stage);
            case GLIDE ->
                mitigate(mitigations, stage, Mitigation.GLIDE_SHORT, Mitigation.GLIDE_LONG, Mitigation.GLIDE_LONGEST);
            case MOVEMENT -> {
                mitigations.mitigate(Mitigation.MOVE_CANCELLED);
                setback(player, level);
            }
            case GROUND -> ground(mitigations, stage);
            case TICK -> tick(mitigations, stage);
            case SETBACK -> setback(player, level);
            case PACKET -> mitigations.mitigate(Mitigation.PACKET_CANCELLED);
            case NONE -> {}
        }
    }

    // who hits what a player cannot goes on with it, and most of the hits between two flags are not flagged
    private static void hit(MitigationProcessor mitigations, MitigationStage stage) {
        attack(mitigations, stage);
        if (stage == MitigationStage.LONGEST) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG_STRONG);
            mitigations.mitigate(Mitigation.ATTACK_REACH_LONG);
            mitigations.mitigate(Mitigation.DEFENSE_LONG_STRONG);
            mitigations.mitigate(Mitigation.SHIELD_LONG);
        } else if (stage == MitigationStage.LASTING) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG);
            mitigations.mitigate(Mitigation.DEFENSE_LONG);
        }
    }

    // for the checks a bad connection can trigger, so a few flags cost nothing
    private static void combat(MitigationProcessor mitigations, MitigationStage stage) {
        if (stage != MitigationStage.FIRST) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_LONG);
        }
    }

    private static void attack(MitigationProcessor mitigations, MitigationStage stage) {
        mitigations.mitigate(Mitigation.ATTACK_CANCELLED);
        if (mitigations.gradual()) {
            if (stage != MitigationStage.FIRST) {
                boolean longest = stage == MitigationStage.LONGEST;
                mitigations.mitigate(longest ? Mitigation.ATTACK_DAMAGE_HALVED_LONG : Mitigation.ATTACK_DAMAGE_HALVED);
            }
            return;
        }
        if (stage == MitigationStage.FIRST) {
            mitigations.mitigate(Mitigation.ATTACK_DAMAGE_SHORT);
            return;
        }
        mitigations.mitigate(Mitigation.ATTACK_DAMAGE_SHORT_STRONG);
        if (stage == MitigationStage.LONGEST) {
            mitigations.mitigate(Mitigation.ATTACK_SHORT);
        }
    }

    private static void itemUse(MitigationProcessor mitigations, MitigationStage stage) {
        mitigate(mitigations, stage, Mitigation.ITEM_USE_SHORT, Mitigation.ITEM_USE_LONG, Mitigation.ITEM_USE_LONGEST);
    }

    private static void inventory(MitigationProcessor mitigations, MitigationStage stage) {
        Mitigation longer = mitigations.gradual() ? Mitigation.INVENTORY_CLICK_LONGER : Mitigation.INVENTORY_CLICK_LONG;
        mitigate(mitigations, stage, Mitigation.INVENTORY_CLICK_SHORT, longer, Mitigation.INVENTORY_CLICK_LONGEST);
    }

    private static void blockBreak(MitigationProcessor mitigations, MitigationStage stage) {
        mitigate(
                mitigations,
                stage,
                Mitigation.BLOCK_BREAK_SHORT,
                Mitigation.BLOCK_BREAK_LONG,
                Mitigation.BLOCK_BREAK_LONGEST);
    }

    private static void blockPlace(MitigationProcessor mitigations, MitigationStage stage) {
        mitigate(
                mitigations,
                stage,
                Mitigation.BLOCK_PLACE_SHORT,
                Mitigation.BLOCK_PLACE_LONG,
                Mitigation.BLOCK_PLACE_LONGEST);
    }

    // a vehicle put back is steered on from there at once, so who keeps flagging gets out
    private static void setback(RookPlayer player, int level) {
        MitigationProcessor mitigations = player.mitigations();
        mitigations.mitigate(Mitigation.SETBACK);
        if (!mitigations.setbacks().inVehicle()) {
            return;
        }
        int vehicleLevel = player.violations().vehicleLevel(player.checks().nanos());
        MitigationStage stage = MitigationStage.of(Math.max(level, vehicleLevel), RIDE_LEVEL);
        if (stage != MitigationStage.FIRST) {
            mitigations.mitigate(stage == MitigationStage.LONGEST ? Mitigation.RIDE_LONG : Mitigation.RIDE_SHORT);
        }
    }

    private static void ground(MitigationProcessor mitigations, MitigationStage stage) {
        mitigations.mitigate(Mitigation.GROUND_CLEARED);
        mitigations.mitigate(Mitigation.SETBACK);
        itemUse(mitigations, stage);
        blockPlace(mitigations, stage);
        blockBreak(mitigations, stage);
        regeneration(mitigations, stage);
    }

    private static void tick(MitigationProcessor mitigations, MitigationStage stage) {
        mitigations.mitigate(Mitigation.SETBACK);
        mitigate(mitigations, stage, Mitigation.TICK_SHORT, Mitigation.TICK_LONG, Mitigation.TICK_LONG);
        itemUse(mitigations, stage);
        regeneration(mitigations, stage);
        if (stage != MitigationStage.FIRST) {
            boolean longest = stage == MitigationStage.LONGEST;
            mitigations.mitigate(longest ? Mitigation.ATTACK_DAMAGE_SHORT_STRONG : Mitigation.ATTACK_DAMAGE_SHORT);
        }
    }

    private static void regeneration(MitigationProcessor mitigations, MitigationStage stage) {
        if (stage != MitigationStage.FIRST) {
            boolean longest = stage == MitigationStage.LONGEST;
            mitigations.mitigate(longest ? Mitigation.REGENERATION_LONG : Mitigation.REGENERATION_SHORT);
        }
    }

    private static void mitigate(
            MitigationProcessor mitigations,
            MitigationStage stage,
            Mitigation first,
            Mitigation lasting,
            Mitigation longest) {
        mitigations.mitigate(
                switch (stage) {
                    case FIRST -> first;
                    case LASTING -> lasting;
                    case LONGEST -> mitigations.gradual() ? longest : lasting;
                });
    }
}
