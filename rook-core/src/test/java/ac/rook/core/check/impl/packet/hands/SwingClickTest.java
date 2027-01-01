/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.hands;

import ac.rook.core.check.impl.packet.hands.swing.SwingClick;
import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SwingClickTest {

    private static final int ENTITY = 71;

    private DigSession session;

    @BeforeEach
    void holdBlock() {
        session = new DigSession(Release.V1_21_11);
        session.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.DIRT);
        session.hotbar(0, ItemType.STONE);
        session.look(DigSession.AT_DIRT);
        session.tickEnd();
    }

    @Test
    void flagsAPlaceWithoutASwing() {
        session.use(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        session.tickEnd();

        assertThat(session.level(SwingClick.INFO)).isEqualTo(1);
    }

    @Test
    void flagsAChargeWithoutASwing() {
        session.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.RESPAWN_ANCHOR);
        session.hotbar(0, ItemType.GLOWSTONE);
        session.use(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        session.tickEnd();

        assertThat(session.level(SwingClick.INFO)).isEqualTo(1);
    }

    @Test
    void allowsAPlaceWithItsSwing() {
        session.use(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        session.swing();
        session.tickEnd();

        assertThat(session.level(SwingClick.INFO)).isZero();
    }

    @Test
    void allowsAPlaceThePlayerIsInTheWayOf() {
        session.placed(DigSession.X, DigSession.Y, DigSession.Z - 1, BlockType.DIRT);
        session.use(DigSession.X, DigSession.Y, DigSession.Z - 1, Direction.NORTH);
        session.tickEnd();

        assertThat(session.level(SwingClick.INFO)).isZero();
    }

    @Test
    void flagsACrystalPlacedWithoutASwing() {
        clickCrystal();

        assertThat(session.level(SwingClick.INFO)).isEqualTo(1);
    }

    @Test
    void allowsACrystalThatAPearlFliesInTheWayOf() {
        pearl(Vector3d.of(DigSession.X + 0.5, DigSession.Y + 1.5, DigSession.Z + 2.0), Vector3d.of(0.0, 0.0, -1.2));
        clickCrystal();

        assertThat(session.level(SwingClick.INFO)).isZero();
    }

    @Test
    void flagsACrystalThatAPearlIsTooFarAwayFor() {
        pearl(Vector3d.of(DigSession.X + 0.5, DigSession.Y + 1.5, DigSession.Z + 30.0), Vector3d.of(0.0, 0.0, -1.2));
        clickCrystal();

        assertThat(session.level(SwingClick.INFO)).isEqualTo(1);
    }

    @Test
    void allowsABlockThatAFallingBlockLandsInTheWayOf() {
        Vector3d above = Vector3d.of(DigSession.X + 0.5, DigSession.Y + 2.8, DigSession.Z - 0.5);
        add(EntityType.FALLING_BLOCK, above, Vector3d.of(0.0, -1.9, 0.0));
        session.use(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        session.tickEnd();

        assertThat(session.level(SwingClick.INFO)).isZero();
    }

    private void clickCrystal() {
        session.placed(DigSession.X, DigSession.Y, DigSession.Z, BlockType.OBSIDIAN);
        session.hotbar(0, ItemType.END_CRYSTAL);
        session.use(DigSession.X, DigSession.Y, DigSession.Z, Direction.NORTH);
        session.tickEnd();
    }

    private void pearl(Vector3d position, Vector3d motion) {
        add(EntityType.ENDER_PEARL, position, motion);
    }

    private void add(EntityType type, Vector3d position, Vector3d motion) {
        session.world()
                .confirmed(() -> session.session().sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
                    add.entityId(ENTITY);
                    add.uuid(new UUID(0L, ENTITY));
                    add.entityType(type);
                    add.position(position);
                    add.rotation(new Rotation(0.0F, 0.0F));
                    add.motion(motion);
                }));
    }
}
