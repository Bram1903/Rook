/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.player;

import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.event.Animate;
import ac.rook.protocol.packet.play.clientbound.entity.event.SwingAnimation;
import ac.rook.protocol.packet.play.serverbound.action.item.Swing;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.Set;

// ServerGamePacketListenerImpl.handleAnimate, from 26.3 handlePunch
public final class PlayerSwings implements ScenePart {

    private static final Set<PacketType<?>> TYPES = Set.of(Play.Serverbound.SWING, Play.Serverbound.PUNCH);

    private final SceneContext context;
    private final RecordedWorld world;
    private final RecordedPlayer player;
    private final PacketQueue queue;

    public PlayerSwings(SceneContext context, RecordedWorld world, RecordedPlayer player, PacketQueue queue) {
        this.context = context;
        this.world = world;
        this.player = player;
        this.queue = queue;
    }

    @Override
    public void onPacket(RecordedPacket packet) {
        if (!TYPES.contains(packet.type())) {
            return;
        }
        if (context.decode(packet, world) instanceof Swing swing) {
            queue.add(animate(swing.hand()));
        } else {
            queue.add(punch());
        }
    }

    private Animate animate(InteractionHand hand) {
        Animate animate = context.rookProtocol().packet(Play.Clientbound.ANIMATE);
        animate.entityId(player.viewerId());
        animate.action(
                InteractionHand.OFF_HAND.equals(hand) ? Animate.Action.SWING_OFF_HAND : Animate.Action.SWING_MAIN_HAND);
        return animate;
    }

    // the off hand only swings with the use of an item, for which a client sends no punch
    private SwingAnimation punch() {
        return player.swing(
                InteractionHand.MAIN_HAND,
                world.player().inventory().mainHand().get(DataComponentType.ATTACK_ANIMATION));
    }
}
