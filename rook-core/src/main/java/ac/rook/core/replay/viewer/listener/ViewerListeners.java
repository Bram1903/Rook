/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.listener;

import ac.rook.core.replay.viewer.stage.ViewerStage;
import ac.rook.core.replay.viewer.stage.ViewerStages;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Priority;
import ac.rook.protocol.event.packet.context.PacketContext;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.ProtocolUser;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public final class ViewerListeners {

    private final Function<ProtocolUser, Optional<ViewerStages>> viewers;

    public ViewerListeners(Function<ProtocolUser, Optional<ViewerStages>> viewers) {
        this.viewers = viewers;
    }

    public void register(ListenerRegistry listeners) {
        toClient(listeners);
        listenToClient(listeners.priority(Priority.EARLIEST));
        cancelFromClient(listeners.priority(Priority.LATEST));
    }

    private void toClient(ListenerRegistry listeners) {
        listeners
                .priority(Priority.EARLIEST)
                .listen(
                        CancelledPackets.TO_CLIENT,
                        (packet, context) -> with(context, stage -> stage.toClient(packet, context)));
        listeners.after(
                Play.Clientbound.PLAYER_POSITION,
                (packet, context) -> with(context, stage -> stage.teleported(packet, context)));
    }

    private void listenToClient(ListenerRegistry first) {
        first.listen(
                CancelledPackets.TO_SERVER,
                (packet, context) -> with(context, stage -> stage.toServer(packet, context)));
        first.listen(
                Play.Serverbound.ACCEPT_TELEPORTATION,
                (packet, context) -> with(context, stage -> stage.acceptTeleportation(packet, context)));
        first.listen(
                Play.Serverbound.CHUNK_BATCH_RECEIVED, (_, context) -> with(context, ViewerStage::chunkBatchReceived));
        first.listen(Play.Serverbound.PONG, (_, context) -> with(context, stage -> stage.pong(context)));
    }

    // the server's own listeners read these before they are cancelled
    private void cancelFromClient(ListenerRegistry last) {
        last.listen(
                CancelledPackets.ACKNOWLEDGEMENTS,
                (packet, context) -> with(context, stage -> stage.toServer(packet, context)));
        last.listen(Play.Serverbound.CLIENT_TICK_END, (_, context) -> with(context, ViewerStage::tickEnd));
        last.listen(
                Play.Serverbound.CONFIGURATION_ACKNOWLEDGED,
                (_, context) -> viewers.apply(context.user()).ifPresent(ViewerStages::end));
    }

    private void with(PacketContext context, Consumer<ViewerStage> task) {
        viewers.apply(context.user()).map(ViewerStages::current).ifPresent(task);
    }
}
