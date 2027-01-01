/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.screen;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.view.ClientTickRate;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.client.ViewerPosition;
import ac.rook.core.replay.viewer.control.Hotbar;
import ac.rook.protocol.packet.ClientboundPacket;

import java.util.ArrayList;
import java.util.List;

// on the thread of the viewer's connection, but ready and expectScene on the replay's
public final class SceneScreen {

    // three ticks of interpolation, and a rider sits down in the next
    private static final int LOADING_TICKS = 5;

    private final ViewerClient client;
    private final Hotbar hotbar;
    private final LevelEntry entry;
    private ContentBatches content;
    private int ticks;
    private volatile boolean loaded;
    // a scene was shown that the client did not get yet
    private volatile boolean expecting;

    public SceneScreen(ViewerClient client, ViewerPosition position, Hotbar hotbar) {
        this.client = client;
        this.hotbar = hotbar;
        this.entry = new LevelEntry(client, position);
        this.content = new ContentBatches(client, List.of());
    }

    public void show(Scene scene) {
        client.send(entry.packets(scene));
        send(scene.content());
        client.send(hotbar.packets());
    }

    public void change(SceneChange change, List<ClientboundPacket> after) {
        // a frozen client never finishes loading
        client.send(ClientTickRate.NORMAL.packets(client.rookProtocol()));
        List<ClientboundPacket> all = new ArrayList<>(change.content());
        all.addAll(after);
        send(all);
    }

    public void batchReceived() {
        content.received();
    }

    public boolean finishesLoading() {
        if (loaded || content.pending()) {
            return false;
        }
        ticks++;
        loaded = ticks >= LOADING_TICKS;
        return loaded;
    }

    public boolean ready() {
        return loaded && !expecting && client.writable();
    }

    public void expectScene() {
        expecting = true;
    }

    private void send(List<ClientboundPacket> packets) {
        loaded = false;
        expecting = false;
        ticks = 0;
        content = new ContentBatches(client, packets);
        content.sendNext();
    }
}
