/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.config.mod.ModKey;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.event.packet.context.Origin;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.serverbound.inventory.screen.RenameItem;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class ModLookup {

    private final RookPlayer player;
    private final LookupScreen screen;
    private final Consumer<ModKey> found;
    private List<ModKey> lookedUp = List.of();
    private boolean sent;

    public ModLookup(RookPlayer player, RookProtocol rookProtocol, Consumer<ModKey> found) {
        this.player = player;
        this.screen = new LookupScreen(rookProtocol);
        this.found = found;
    }

    public void send(List<ModKey> keys, long nanos) {
        if (sent || keys.isEmpty() || player.user().bundleOpen()) {
            return;
        }
        sent = true;
        lookedUp = keys;
        player.recording().event(KeyLookup.TYPE, new KeyLookup(keys.size()), nanos);
        screen.send(player, keys);
        player.queueToPostPing(() -> lookedUp = List.of());
    }

    public boolean isOwn(AfterContext context) {
        return context.origin() == Origin.ROOK;
    }

    public boolean closes(ClientboundContainerClose packet, AfterContext context) {
        return isOwn(context) && packet.containerId() == LookupScreen.CONTAINER_ID;
    }

    public boolean onPacket(RenameItem packet) {
        if (packet.name().isEmpty()) {
            return !lookedUp.isEmpty(); // AnvilScreen.resize, which writes the same name again after it
        }
        Optional<LookupName> name = LookupName.of(packet);
        if (name.isEmpty() || name.get().index() < 0 || name.get().index() >= lookedUp.size()) {
            return false;
        }
        ModKey key = lookedUp.get(name.get().index());
        if (name.get().knows(key)) {
            found.accept(key);
        }
        return true;
    }
}
