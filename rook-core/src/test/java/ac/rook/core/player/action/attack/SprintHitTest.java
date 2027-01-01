/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.packet.play.serverbound.player.PlayerCommand;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// Player.attack slows a sprinting attacker down only with a charged hit
class SprintHitTest {

    private static final int HOTBAR = 36;
    private static final int CHARGE_TICKS = 5; // Player.getAttackStrengthScale above 0.9 at 4 attacks a second

    private final AttackSession session = new AttackSession(Release.V1_21_11);

    @Test
    void aChargedHitSlows() {
        items();
        ticks(CHARGE_TICKS * 2);

        assertThat(slowedByHit()).isTrue();
    }

    // MultiPlayerGameMode.tick sends the slot of a key ahead of Minecraft.handleKeybinds, which selects the old one
    // again
    @Test
    void aHitBehindAnotherSlotAndBackMayNotBeCharged() {
        items();
        ticks(CHARGE_TICKS * 2);
        select(1);
        select(0);

        assertThat(slowedByHit()).isFalse();
    }

    @Test
    void aHitBehindAnotherSlotWithTheSameItemIsCharged() {
        items();
        ticks(CHARGE_TICKS * 2);
        select(2);
        select(0);

        assertThat(slowedByHit()).isTrue();
    }

    // Minecraft.startAttack resets the charge for a missed click as well
    @Test
    void aHitOfAListedSpectatorMayNotBeCharged() {
        items();
        session.world()
                .confirmed(() -> session.session()
                        .sendPlayerInfo(
                                session.player().user().uniqueId(),
                                GameMode.SPECTATOR,
                                Action.ADD_PLAYER,
                                Action.UPDATE_GAME_MODE));
        ticks(CHARGE_TICKS * 2);

        assertThat(slowedByHit()).isFalse();
    }

    // Player.tick finds Player.lastItemInMainHand empty in the first tick of a new player
    @Test
    void theFirstTickOfAPlayerDoesNotCharge() {
        respawn();
        ticks(CHARGE_TICKS);

        assertThat(slowedByHit()).isFalse();
    }

    @Test
    void theTicksBehindItDo() {
        respawn();
        ticks(CHARGE_TICKS + 1);

        assertThat(slowedByHit()).isTrue();
    }

    private void respawn() {
        session.world().confirmed(() -> {
            session.session().sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
                respawn.dataToKeep(Set.of());
            });
            session.session().sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
                teleport.id(1);
                teleport.position(Vector3d.of(0.0, 64.0, 0.0));
                teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
                teleport.rotation(new Rotation(0.0F, 0.0F));
                teleport.relatives(Set.of());
            });
        });
        session.session().send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> accept.id(1));
        session.moved(0.0, 64.0, 0.0, 0.0F);
        session.session().tickEnd();
        session.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
    }

    private void items() {
        session.world().confirmed(() -> {
            item(HOTBAR, ItemType.DIAMOND_SWORD);
            item(HOTBAR + 1, ItemType.END_CRYSTAL);
            item(HOTBAR + 2, ItemType.DIAMOND_SWORD);
        });
    }

    private void item(int slot, ItemType type) {
        session.world().setSlot(0, slot, session.player().user().data().itemStack(type, 1));
    }

    private void ticks(int count) {
        for (int tick = 0; tick < count; tick++) {
            session.standAt(0.0, 64.0, 0.0);
        }
    }

    private void select(int slot) {
        session.session().send(Play.Serverbound.SET_CARRIED_ITEM, packet -> packet.slot(slot));
    }

    private boolean slowedByHit() {
        session.addPlayer(AttackSession.TARGET, -2.0, 64.0, 0.0);
        session.session().send(Play.Serverbound.PLAYER_COMMAND, command -> {
            command.entityId(session.player().user().entityId());
            command.action(PlayerCommand.Action.START_SPRINTING);
        });
        session.attack(AttackSession.TARGET);
        return session.player().attacks().newest().slowsAttacker();
    }
}
