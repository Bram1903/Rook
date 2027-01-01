/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.screen;

import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.chunk.ChunkBatchFinished;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;

import java.util.ArrayList;
import java.util.List;

// ServerPlayer's PlayerChunkSender, a client acknowledges each batch
final class ContentBatches {

    private static final int CHUNKS_PER_BATCH = 64;

    private final ViewerClient client;
    private final List<ClientboundPacket> content;
    private int next;
    private int unacknowledged;

    ContentBatches(ViewerClient client, List<ClientboundPacket> content) {
        this.client = client;
        this.content = content;
    }

    boolean pending() {
        return unacknowledged > 0;
    }

    void received() {
        unacknowledged--;
        if (next < content.size()) {
            sendNext();
        }
    }

    void sendNext() {
        List<ClientboundPacket> batch = new ArrayList<>();
        batch.add(client.packet(Play.Clientbound.CHUNK_BATCH_START));
        int chunks = 0;
        while (next < content.size() && chunks < CHUNKS_PER_BATCH) {
            ClientboundPacket packet = content.get(next++);
            chunks += packet instanceof LevelChunkWithLight ? 1 : 0;
            batch.add(packet);
        }
        ChunkBatchFinished finished = client.packet(Play.Clientbound.CHUNK_BATCH_FINISHED);
        finished.batchSize(chunks);
        batch.add(finished);
        unacknowledged++;
        client.send(batch);
    }
}
