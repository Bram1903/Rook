/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack;

import ac.rook.core.PlaySession;
import ac.rook.core.entity.EntitySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.attack.hit.EntityHit;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;

public final class AttackSession {

    public static final int TARGET = 7;
    public static final float EAST = -90.0F;
    public static final float SOUTH = 0.0F;

    private static final float WEST = 90.0F;

    private final Release release;
    private final EntitySession entities;

    public AttackSession(Release release) {
        this(release, new PlaySession(release));
    }

    public AttackSession(Release release, PlaySession session) {
        this.release = release;
        this.entities = new EntitySession(new WorldSession(session), null);
        session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        standAt(0.0, 64.0, 0.0);
    }

    public RookPlayer player() {
        return world().player();
    }

    public PlaySession session() {
        return world().session();
    }

    public WorldSession world() {
        return entities.world();
    }

    public EntitySession entities() {
        return entities;
    }

    public void standAt(double x, double y, double z) {
        moved(x, y, z, WEST);
        session().tickEnd();
    }

    public void addPlayer(int id, double x, double y, double z) {
        world().receive(entities.add(id, EntityType.PLAYER, x, y, z));
    }

    public EntityHit attackLooking(float yaw) {
        attack(TARGET);
        session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(yaw, 0.0F)));
        session().tickEnd();
        return player().attacks().get(0);
    }

    public void interactLooking(float yaw) {
        session().send(Play.Serverbound.INTERACT, interact -> {
            interact.entityId(TARGET);
            interact.action(Interact.Action.INTERACT);
            interact.hand(InteractionHand.MAIN_HAND);
            interact.position(Vector3d.of(-0.3, 1.62, 0.0));
        });
        session().send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(yaw, 0.0F)));
        session().tickEnd();
    }

    public void attack(int id) {
        if (release.protocol().isAtLeast(Release.V26_1)) {
            session().send(Play.Serverbound.ATTACK, attack -> attack.entityId(id));
        } else {
            session().send(Play.Serverbound.INTERACT, interact -> {
                interact.entityId(id);
                interact.action(Interact.Action.ATTACK);
            });
        }
        session().swing(release);
    }

    public void moved(double x, double y, double z, float yaw) {
        session().send(Play.Serverbound.MOVE_PLAYER_POS_ROT, move -> {
            move.position(Vector3d.of(x, y, z));
            move.rotation(new Rotation(yaw, 0.0F));
            move.onGround(true);
        });
    }
}
