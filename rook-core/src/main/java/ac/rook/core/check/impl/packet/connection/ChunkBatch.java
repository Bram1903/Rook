/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.connection;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.check.type.PongCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.connection.response.ChunkBatches;
import ac.rook.protocol.packet.common.serverbound.Pong;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.player.state.ChunkBatchReceived;
import ac.rook.protocol.packet.type.PacketTypes;

public final class ChunkBatch implements PacketCheck<ChunkBatchReceived>, PongCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Chunk", "Batch", "Acknowledged chunk batches out of order")
            .alertAt(1, 5)
            .banAt(10);

    @Override
    public PacketTypes<ChunkBatchReceived> packetTypes() {
        return PacketTypes.of(Play.Serverbound.CHUNK_BATCH_RECEIVED);
    }

    @Override
    public void packet(RookPlayer player, ChunkBatchReceived packet) {
        if (!player.chunkBatches().lastExpected()) {
            flagAndMitigate(player, MitigationLadder.PACKET, "no batch sent");
        }
    }

    @Override
    public void pong(RookPlayer player, Pong packet) {
        ChunkBatches batches = player.chunkBatches();
        if (batches.overdue()) {
            batches.clearOverdue();
            flag(player, "batch not confirmed");
        }
    }
}
