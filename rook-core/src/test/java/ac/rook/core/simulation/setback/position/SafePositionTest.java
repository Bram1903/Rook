/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import ac.rook.core.entity.EntitySession;
import ac.rook.core.simulation.Everywhere;
import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.core.simulation.tick.position.ClientPlacements;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SafePositionTest {

    private static final int BOAT = 7;

    @Test
    void noGroundFarBelowIsOneToGoBackTo() {
        Location ground = new Location().position(8.5, 64.0, 8.5);
        Location high = new Location().position(8.5, 164.0, 8.5);
        AcceptedPosition accepted = new AcceptedPosition();
        accepted.set(high, 0.0, Vector3d.ZERO, ClientPlacements.NONE);

        assertThat(new SafePosition().onLastGround(accepted, high, ground, true, new Everywhere()))
                .isNull();
    }

    @Test
    void aTeleportIntoTheAirIsNoGroundToGoBackTo() {
        WorldSession session = new WorldSession(Release.V1_21_11);
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, 64.0, 8.5);
        AcceptedPositions positions = new AcceptedPositions();
        Location inTheAir = new Location().position(8.5, 76.0, 8.5);
        positions.teleported(inTheAir);
        SetbackGround ground = session.standingGround();

        SetbackPosition place = new SafePosition()
                .onLastGround(positions.safest(ground), inTheAir, positions.newestOnGround(), true, ground);

        assertThat(place).isNull();
    }

    // AbstractBoat is 0.5625 high, and a player stands on it
    @Test
    void aBoatInTheAirCarriesAPlayer() {
        EntitySession entities = new EntitySession(Release.V1_21_11);
        WorldSession session = entities.world();
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(8.5, 64.0, 8.5);
        entities.receive(entities.add(BOAT, EntityType.OAK_BOAT, 8.5, 80.0, 8.5));
        SetbackGround ground = session.standingGround();

        assertThat(SafePosition.isOnGround(new Location().position(8.5, 80.5625, 8.5), ground))
                .isTrue();
        assertThat(SafePosition.isOnGround(new Location().position(11.5, 80.5625, 8.5), ground))
                .isFalse();
    }

    // ShulkerBoxBlockEntity.getBoundingBox, half a block higher once it is open
    @Test
    void theLidOfAnOpenShulkerBoxCarriesAPlayer() {
        WorldSession session = new WorldSession(Release.V1_21_11);
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(2.5, 64.0, 8.5);
        session.confirmed(() -> session.block(8, 80, 8, BlockType.SHULKER_BOX));
        assertThat(carries(session)).isFalse();

        session.confirmed(() -> session.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(new BlockPosition(8, 80, 8));
            event.blockType(BlockType.SHULKER_BOX);
            event.eventType(1);
            event.eventData(1);
        }));
        assertThat(carries(session)).isTrue();
    }

    private static boolean carries(WorldSession session) {
        return SafePosition.isOnGround(new Location().position(8.5, 81.5, 8.5), session.standingGround());
    }
}
