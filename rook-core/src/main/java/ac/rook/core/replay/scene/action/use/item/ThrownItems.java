/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.item;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.action.ActionPackets;
import ac.rook.core.replay.scene.action.ActionSwings;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCreativeModeSlot;
import ac.rook.protocol.world.inventory.ContainerInput;

// what is thrown out of a menu, by AbstractContainerMenu.doClick and
// ServerGamePacketListenerImpl.handleSetCreativeModeSlot
public final class ThrownItems implements ScenePart {

    private static final int OUTSIDE = -999; // AbstractContainerMenu.SLOT_CLICKED_OUTSIDE

    private final SceneContext context;
    private final RecordedWorld world;
    private final ActionSwings swings;
    // as it was before a click, since the recorded inventory follows at once
    private boolean hasCarriedItem;

    public ThrownItems(SceneContext context, RecordedWorld world, ActionPackets packets) {
        this.context = context;
        this.world = world;
        this.swings = packets.swings();
        this.hasCarriedItem = hasCarriedItem();
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if ((packet.type().equals(Play.Serverbound.CONTAINER_CLICK)
                        || packet.type().equals(Play.Serverbound.SET_CREATIVE_MODE_SLOT))
                && thrown(context.decode(packet, world))) {
            swings.drop();
        }
        hasCarriedItem = hasCarriedItem();
    }

    private boolean thrown(Packet packet) {
        return switch (packet) {
            // an empty slot does not change
            case ContainerClick click
            when ContainerInput.THROW.equals(click.containerInput()) ->
                !click.changedSlots().isEmpty();
            case ContainerClick click ->
                click.slot() == OUTSIDE && ContainerInput.PICKUP.equals(click.containerInput()) && hasCarriedItem;
            case SetCreativeModeSlot set -> set.slot() < 0 && !set.item().isEmpty();
            default -> false;
        };
    }

    private boolean hasCarriedItem() {
        return !world.player().inventory().carried().stack().isEmpty();
    }
}
