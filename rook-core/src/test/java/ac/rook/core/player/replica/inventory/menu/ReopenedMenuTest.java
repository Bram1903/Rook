/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.menu;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Minecraft.setScreen gives the mouse back to the player until the next menu opens
class ReopenedMenuTest {

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @Test
    void aMenuTheServerReplacesStaysOpen() {
        open(6);
        world.session().tickEnd();
        open(7);

        assertThat(menus().stayedOpen()).isTrue();
    }

    @Test
    void aMenuTheClientClosedDidNotStayOpen() {
        open(6);
        world.session().tickEnd();
        world.session().send(Play.Serverbound.CONTAINER_CLOSE, close -> close.containerId(6));
        open(7);

        assertThat(menus().stayedOpen()).isFalse();
    }

    private void open(int containerId) {
        world.confirmed(() -> world.openChest(containerId));
    }

    private Menus menus() {
        return world.player().inventory().menus();
    }
}
