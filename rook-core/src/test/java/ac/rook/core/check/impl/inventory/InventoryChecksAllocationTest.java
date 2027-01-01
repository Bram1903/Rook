/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory;

import ac.rook.core.check.impl.inventory.click.ClickSlot;
import ac.rook.core.check.impl.inventory.click.ClickType;
import ac.rook.core.check.impl.inventory.open.movement.InventoryMove;
import ac.rook.core.check.impl.inventory.open.slot.InventorySlot;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryChecksAllocationTest {

    private static final int PACKETS = 20_000;
    private static final CheckRegistry EVERY_TICK_OR_CLICK = new CheckRegistry(List.of(
            new RegisteredCheck(InventoryMove.INFO, InventoryMove::new),
            new RegisteredCheck(InventorySlot.INFO, InventorySlot::new),
            new RegisteredCheck(ClickSlot.INFO, ClickSlot::new),
            new RegisteredCheck(ClickType.INFO, ClickType::new)));

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aTickEndAndAClickUnderAnOpenInventoryAllocateNothing() {
        InventoryCheckSession session = new InventoryCheckSession(Release.V26_4, EVERY_TICK_OR_CLICK);
        session.receive(session.openChest());
        ServerboundPacket tickEnd = session.session().packet(Play.Serverbound.CLIENT_TICK_END, _ -> {});
        ServerboundPacket click = session.session().packet(Play.Serverbound.CONTAINER_CLICK, packet -> {
            packet.containerId(InventoryCheckSession.CHEST);
            packet.slot(0);
            packet.containerInput(ContainerInput.PICKUP);
            packet.changedSlots(Map.of());
            packet.carriedItem(HashedStack.EMPTY);
        });
        long[] bytes = new long[1];
        session.session().onPlayerThread(player -> {
            for (int packet = 0; packet < PACKETS * 2; packet++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                if (packet % 2 == 0) {
                    player.checks().tickEnd(packet);
                }
                player.checks().packet(packet % 2 == 0 ? tickEnd : click, packet);
                long after = threads.getCurrentThreadAllocatedBytes();
                if (packet >= PACKETS) {
                    bytes[0] += after - before;
                }
            }
        });

        assertThat(session.flags()).isEmpty();
        assertThat(bytes[0]).isLessThan(PACKETS); // the JVM may allocate once while it compiles
    }
}
