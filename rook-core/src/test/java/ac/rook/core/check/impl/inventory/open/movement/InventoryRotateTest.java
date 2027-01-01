/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.movement;

import ac.rook.core.check.impl.inventory.InventoryCheckSession;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryRotateTest {

    private final InventoryCheckSession session = new InventoryCheckSession(Release.V1_21_11);

    @BeforeEach
    void openChest() {
        rotate(10.0F);
        session.tickEnd();
        session.receive(session.openChest());
        session.tickEnd();
    }

    @Test
    void flagsARotationWithAMenuOpen() {
        rotate(20.0F);

        assertThat(session.flags()).hasSize(1);
    }

    // LocalPlayer.clientSideCloseContainer gives the mouse back until the next screen is up
    @Test
    void allowsARotationBetweenTwoMenus() {
        int[] closed = session.serverTick(() -> session.sendToClient(Play.Clientbound.CONTAINER_CLOSE, _ -> {}));
        int[] opened = session.openChest();
        session.receive(closed);
        session.receive(opened);
        rotate(20.0F);
        assertThat(session.flags()).isEmpty();
        session.tickEnd();

        rotate(30.0F);
        assertThat(session.flags()).hasSize(1);
    }

    // LocalPlayer.tick sends nothing until the level has loaded, so what the mouse did ahead of the menu comes then
    @Test
    void allowsTheRotationFromBeforeTheLevelLoaded() {
        respawn();
        session.send(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.containerId(InventoryMenu.CONTAINER_ID);
            click.slot(9);
            click.containerInput(ContainerInput.PICKUP);
            click.changedSlots(Map.of());
            click.carriedItem(HashedStack.EMPTY);
        });
        session.tickEnd();
        session.tickEnd();

        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        rotate(20.0F);
        session.tickEnd();
        assertThat(session.flags()).isEmpty();

        rotate(30.0F);
        assertThat(session.flags()).hasSize(1);
    }

    private void respawn() {
        session.receive(session.serverTick(() -> {
            session.sendToClient(Play.Clientbound.RESPAWN, respawn -> {
                respawn.commonPlayerSpawnInfo(
                        CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
                respawn.dataToKeep(Set.of());
            });
            session.sendToClient(Play.Clientbound.CONTAINER_CLOSE, _ -> {});
        }));
        session.tickEnd();
        session.tickEnd();
    }

    private void rotate(float yaw) {
        session.send(Play.Serverbound.MOVE_PLAYER_ROT, move -> move.rotation(new Rotation(yaw, 0.0F)));
    }
}
