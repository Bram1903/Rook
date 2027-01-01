/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.health;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEntityData;
import ac.rook.protocol.packet.play.clientbound.player.PlayerCombatKill;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.clientbound.player.login.Login;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.serverbound.player.ClientCommand;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;

public final class HealthTracker {

    private final RookPlayer player;
    private final SplitState<Boolean> deadOrDying;
    private final RespawnScreen respawnScreen;

    public HealthTracker(RookPlayer player) {
        this.player = player;
        this.deadOrDying = player.health().deadOrDying();
        this.respawnScreen = player.health().respawnScreen();
    }

    public void setHealth(SetHealth packet, AfterContext context) {
        if (!context.cancelled()) {
            setHealth(packet.health());
        }
    }

    private void setHealth(float health) {
        deadOrDying.set(health <= 0.0F);
        if (health <= 0.0F) {
            respawnScreen.died();
        }
    }

    public void setEntityData(SetEntityData packet, AfterContext context) {
        if (!player.isOwn(packet.entityId(), context)) {
            return;
        }
        Float health = packet.entityData(EntityType.PLAYER).get(LivingEntity.HEALTH);
        if (health != null) {
            setHealth(health);
        }
    }

    public void playerCombatKill(PlayerCombatKill packet, AfterContext context) {
        if (player.isOwn(packet.playerId(), context)) {
            respawnScreen.died();
        }
    }

    public void gameEvent(GameEvent packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        if (GameEvent.Type.WIN_GAME.equals(packet.event())) {
            respawnScreen.won();
        } else if (GameEvent.Type.IMMEDIATE_RESPAWN.equals(packet.event())) {
            respawnScreen.showsDeath(packet.parameter() == 0.0F);
        }
    }

    public void clientCommand(ClientCommand packet) {
        if (ClientCommand.Action.PERFORM_RESPAWN.equals(packet.action())) {
            respawnScreen.respawnRequested();
        }
    }

    public void login(Login packet, AfterContext context) {
        if (!context.cancelled()) {
            deadOrDying.set(false);
            respawnScreen.newPlayer();
            respawnScreen.showsDeath(packet.showDeathScreen());
        }
    }

    public void respawn(Respawn packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        deadOrDying.set(false);
        if (!packet.dataToKeep().contains(Respawn.DataToKeep.KEEP_ENTITY_DATA)) {
            respawnScreen.newPlayer();
        }
    }
}
