/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.read;

import ac.rook.protocol.connection.hold.ConnectionHolds;
import ac.rook.protocol.connection.position.ConnectionPositions;
import ac.rook.protocol.connection.position.ReadPosition;
import ac.rook.protocol.connection.recording.ConnectionRecording;
import ac.rook.protocol.connection.serial.ConnectionSerials;
import ac.rook.protocol.event.table.PacketRows;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.user.pipeline.Position;

public final class ReadFilter {
    private final ConnectionPositions positions;
    private final ConnectionRecording recording;
    private final ConnectionHolds holds;
    private final ConnectionSerials serials;

    public ReadFilter(
            ConnectionPositions positions,
            ConnectionRecording recording,
            ConnectionHolds holds,
            ConnectionSerials serials) {
        this.positions = positions;
        this.recording = recording;
        this.holds = holds;
        this.serials = serials;
    }

    public boolean shouldRead(Position position, PacketFlow flow, int id) {
        ReadPosition at = positions.at(position);
        if (at == null) {
            return false;
        }
        if (recording.recording(at) || holds.holding(position, flow) || sending(position, flow)) {
            return true;
        }
        PacketRows rows = positions.rows(at);
        if (rows == null) {
            return at.phases().phase(flow) == Phase.HANDSHAKE;
        }
        return rows.shouldRead(at.phases().table(flow), id);
    }

    // a send of Rook's own may be of another phase than the position's, so its id means nothing here
    private boolean sending(Position position, PacketFlow flow) {
        return position != Position.CLIENT && serials.of(flow).sending();
    }
}
