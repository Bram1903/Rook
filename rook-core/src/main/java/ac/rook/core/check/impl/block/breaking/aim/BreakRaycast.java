/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.block.breaking.aim;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHitText;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.component.DataComponentType;

public final class BreakRaycast implements PacketCheck<PlayerAction>, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.BLOCK, "Break", "Raycast", "Broke a block without looking at it")
            .alertAt(1, 5)
            .gradualMitigations()
            .lastingMitigationsAt(5);

    private static final int MISS_TIME = 10; // Minecraft.startAttack

    private long lastSwungAway = Dig.NEVER;
    private long lastPossibleMiss = Dig.NEVER;
    private long lastSilentAway = Dig.NEVER;

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction packet) {
        if (PlayerActions.breaks(packet.action()) && player.blockHits().newest().missesFromPosition()) {
            flagAndMitigate(
                    player,
                    MitigationLadder.BREAK,
                    BlockHitText.raycast(player.blockHits().newest()));
        }
    }

    @Override
    public void tickEnd(RookPlayer player) {
        checkFace(player);
        long tick = player.ticks().count();
        Dig dig = player.dig();
        if (!dig.runsThroughTick() || dig.mayBreakInstantly()) {
            reset();
            return;
        }
        if (mayHaveSelectedPiercing(player.inventory())) {
            lastSwungAway = Dig.NEVER;
        }
        int swings = dig.actions().breakingSwings();
        boolean mayPause = mayPauseDig(player);
        if (swings == 0 && mayPause) {
            lastSwungAway = Dig.NEVER; // Minecraft.continueAttack clears missTime as the key is let go
        }
        TriState couldPick = player.blockHits().digPick().couldPickIn(tick);
        if (dig.mayBeInDelay() || couldPick.isUnknown()) {
            if (swings > 0) {
                lastPossibleMiss = tick;
            }
            return;
        }
        boolean away = couldPick.isFalse();
        if (swings > 0) {
            swung(player, dig, tick, swings, away);
        } else if (away
                && tick - lastPossibleMiss >= MISS_TIME
                && !mayPause
                && !mayHaveHeldPiercing(player)
                && !mayLookAtProtected(player)) {
            lastSilentAway = tick;
        }
    }

    private void checkFace(RookPlayer player) {
        BlockHits hits = player.blockHits();
        for (int index = 0; index < hits.count(); index++) {
            BlockHit hit = hits.get(index);
            if (hit.kind().breaks() && hit.lateOffFace()) {
                flagAndMitigate(player, MitigationLadder.BREAK, BlockHitText.raycast(hit));
            }
        }
    }

    private void reset() {
        lastSwungAway = Dig.NEVER;
        lastPossibleMiss = Dig.NEVER;
        lastSilentAway = Dig.NEVER;
    }

    private void swung(RookPlayer player, Dig dig, long tick, int swings, boolean away) {
        if (tick - lastSwungAway < MISS_TIME) {
            flagCause(player, dig, "swung " + (tick - lastSwungAway) + " ticks after swinging while looking away");
        }
        if (swings == 1 && lastSilentAway != Dig.NEVER) {
            flagCause(player, dig, "broke on " + (tick - lastSilentAway) + " ticks after looking away");
        }
        lastSilentAway = Dig.NEVER;
        if (away) {
            lastSwungAway = tick;
        }
        if (player.blockHits().digPick().mayMissIn(tick)) {
            lastPossibleMiss = tick;
        }
    }

    private void flagCause(RookPlayer player, Dig dig, String cause) {
        flagAndMitigate(player, MitigationLadder.BREAK, dig.block() + ", " + cause);
    }

    // a slot key pressed behind the packet of the last tick, of which the next packet is the only trace
    private static boolean mayHaveSelectedPiercing(Inventory inventory) {
        return inventory.selectedSlot().sentThisTick()
                && inventory.hotbarHas(DataComponentType.PIERCING_WEAPON).canBeTrue();
    }

    // a slot key and a scroll back before the next tick are never sent
    private static boolean mayHaveHeldPiercing(RookPlayer player) {
        return player.inventory().hotbarHas(DataComponentType.PIERCING_WEAPON).canBeTrue();
    }

    // MultiPlayerGameMode.startDestroyBlock sends nothing for a block the player may not break, and stops no dig
    private static boolean mayLookAtProtected(RookPlayer player) {
        return player.gameMode().is(GameMode.ADVENTURE).canBeTrue()
                || player.blockHits().digPick().mayPassBorder();
    }

    // Minecraft.continueAttack, which stops no dig either then
    private static boolean mayPauseDig(RookPlayer player) {
        return player.inventory().usingItem().using().canBeTrue()
                || player.inventory().selectedPierces().canBeTrue();
    }
}
