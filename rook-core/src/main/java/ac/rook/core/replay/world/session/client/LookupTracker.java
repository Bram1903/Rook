/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.session.client;

import ac.rook.core.player.client.mod.lookup.LookupName;
import ac.rook.core.replay.recording.entry.PacketPlace;
import ac.rook.core.replay.world.packet.PacketListeners;
import ac.rook.core.replay.world.session.RecordedSession;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.RenameItem;

// Rook's lookup of a client's mods, which is in the recording as it was sent
public final class LookupTracker {

    private final RecordedSession session;

    public LookupTracker(RecordedSession session) {
        this.session = session;
    }

    public void listen(PacketListeners listeners) {
        listeners.listen(Play.Clientbound.CONTAINER_SET_SLOT, this::containerSetSlot);
        listeners.listen(Play.Serverbound.RENAME_ITEM, this::renameItem);
    }

    private void containerSetSlot(ContainerSetSlot packet, PacketPlace place) {
        LookupName.key(packet).ifPresent(key -> keys(keys().with(key)));
    }

    private void renameItem(RenameItem packet, PacketPlace place) {
        LookupName.of(packet).ifPresent(name -> keys(keys().withShown(name)));
    }

    private RecordedKeys keys() {
        return session.client().keys();
    }

    private void keys(RecordedKeys keys) {
        session.client(session.client().withKeys(keys));
    }
}
