/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.level;

import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.LastPackets;
import ac.rook.core.replay.world.packet.PacketKey;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.border.InitializeBorder;
import ac.rook.protocol.packet.play.clientbound.world.border.SetBorderLerpSize;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.packet.play.clientbound.world.state.SetTime;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.dimension.clock.WorldClock;

import java.util.List;

public final class LevelTracker {

    private static final List<PacketType<? extends ClientboundPacket>> BORDER = List.of(
            Play.Clientbound.SET_BORDER_CENTER,
            Play.Clientbound.SET_BORDER_SIZE,
            Play.Clientbound.SET_BORDER_WARNING_DELAY,
            Play.Clientbound.SET_BORDER_WARNING_DISTANCE);

    private final LastPackets packets;

    public LevelTracker(LastPackets packets) {
        this.packets = packets;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.SET_TIME, this::setTime);
        listeners.listen(Play.Clientbound.GAME_EVENT, this::gameEvent);
        listeners.listen(Play.Clientbound.INITIALIZE_BORDER, this::initializeBorder);
        listeners.listen(Play.Clientbound.SET_BORDER_LERP_SIZE, this::setBorderLerpSize);
        for (PacketType<? extends ClientboundPacket> type : BORDER) {
            listeners.listen(type, this::set);
        }
    }

    private void set(ClientboundPacket packet, PacketPlace place) {
        packets.set(packet.type(), place);
    }

    // from 26.1 a packet names only the clocks that were set
    private void setTime(SetTime packet, PacketPlace place) {
        packets.set(packet.type(), place);
        for (WorldClock clock : packet.clockUpdates().keySet()) {
            packets.set(new PacketKey(packet.type(), clock), place);
        }
    }

    private void gameEvent(GameEvent packet, PacketPlace place) {
        GameEvent.Type event = packet.event();
        if (GameEvent.Type.START_RAINING.equals(event) || GameEvent.Type.STOP_RAINING.equals(event)) {
            packets.set(new PacketKey(packet.type(), GameEvent.Type.START_RAINING), place);
        } else if (GameEvent.Type.RAIN_LEVEL_CHANGE.equals(event)
                || GameEvent.Type.THUNDER_LEVEL_CHANGE.equals(event)) {
            packets.set(new PacketKey(packet.type(), event), place);
        }
    }

    private void initializeBorder(InitializeBorder packet, PacketPlace place) {
        BORDER.forEach(type -> packets.set(type, place));
    }

    private void setBorderLerpSize(SetBorderLerpSize packet, PacketPlace place) {
        packets.set(Play.Clientbound.SET_BORDER_SIZE, place);
    }
}
