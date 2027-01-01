/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.strength;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.UnsentSwing;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.state.TriState;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;

public final class AttackStrengthTracker {

    private final RookPlayer player;
    private boolean sprintAttack;

    public AttackStrengthTracker(RookPlayer player) {
        this.player = player;
    }

    public void attack() {
        double attackSpeed = player.attributes().max(Attribute.ATTACK_SPEED);
        player.attackStrength().attack(player.inventory().selected(), attackSpeed);
    }

    // Player.attack slows a sprinting attacker down when the hit counts
    public void attack(int targetId) {
        EntityHit hit = player.attacks().newest();
        TrackedEntity target = player.entities().entity(targetId);
        sprintAttack |= player.flags().sprinting().is(true).canBeTrue()
                && mayBeCharged()
                && (target == null || countsOnClient(target.type()));
        if (hit != null && target != null) {
            hit.slowsAttacker(hit.unknown() == null
                    && certainlyCountsOnClient(target)
                    && player.flags().sprinting().is(true).isTrue()
                    && charged());
        }
        attack();
    }

    // Player.attack stops the sprint as it slows, so one attack a tick slows at most
    public TriState slowed() {
        if (!sprintAttack) {
            return TriState.FALSE;
        }
        EntityHits attacks = player.attacks();
        for (int index = 0; index < attacks.count(); index++) {
            if (attacks.get(index).slowsAttacker()) {
                return TriState.TRUE;
            }
        }
        return TriState.UNKNOWN;
    }

    // Entity.hurtClient is false for every other living entity
    private boolean countsOnClient(EntityType type) {
        return EntityType.PLAYER.equals(type) || !player.user().data().isOfKind(type, EntityKind.LIVING);
    }

    // hurtClient of RemotePlayer, EndCrystal and VehicleEntity
    private static boolean certainlyCountsOnClient(TrackedEntity target) {
        return EntityType.PLAYER.equals(target.type())
                || EntityType.END_CRYSTAL.equals(target.type())
                || target.boatOrMinecart();
    }

    private boolean mayBeCharged() {
        double attackSpeed = player.attributes().max(Attribute.ATTACK_SPEED);
        return player.attackStrength().mayBeCharged(attackSpeed);
    }

    private boolean charged() {
        double attackSpeed = player.attributes().min(Attribute.ATTACK_SPEED);
        return player.attackStrength().charged(player.inventory().selected(), attackSpeed);
    }

    public void setCarriedItem() {
        player.attackStrength().setCarriedItem(player.inventory().selected());
    }

    public void mayHaveReset() {
        player.attackStrength().mayHaveReset();
    }

    // MultiPlayerGameMode.stopDestroyBlock, and no other action resets it. Called ahead of the dig it ends
    public void playerAction(PlayerAction packet) {
        if (PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(packet.action())
                && player.dig().digging()) {
            mayHaveReset();
        }
    }

    public void newPlayer() {
        player.transactions().queueToPrePing(player.attackStrength()::mayHaveReset);
        player.queueToPostPing(player.attackStrength()::newPlayer);
    }

    // LocalPlayer.tick runs only once the client has loaded
    public void tickEnd() {
        sprintAttack = false;
        boolean slotSent = player.inventory().selectedSlot().sentThisTick();
        player.attackStrength().tickEnd(player.inventory().selected(), slotSent);
        if (UnsentSwing.possible(player)) {
            mayHaveReset();
        }
        if (!player.clientLoad().loaded().isTrue()) {
            player.attackStrength().newPlayer();
        }
    }
}
