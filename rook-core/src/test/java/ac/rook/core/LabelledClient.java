/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// the packets of play a test's client sends, each named, so what reached the server reads as their names
public final class LabelledClient {

    private final TestConnection connection;
    private final Map<String, String> labels = new HashMap<>();

    public LabelledClient(TestConnection connection) {
        this.connection = connection;
    }

    public void attack(int entity) {
        label("attack " + entity, connection.send(Play.Serverbound.ATTACK, attack -> attack.entityId(entity)));
    }

    public void click(int slot) {
        label("click " + slot, connection.send(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.slot(slot);
            click.containerInput(ContainerInput.PICKUP);
            click.carriedItem(HashedStack.EMPTY);
            click.changedSlots(Map.of());
        }));
    }

    public void swing() {
        label("swing", connection.send(Play.Serverbound.PUNCH, _ -> {}));
    }

    // four moves that differ in their two flags
    public void move(int move) {
        label("move " + move, connection.send(Play.Serverbound.MOVE_PLAYER_STATUS_ONLY, status -> {
            status.onGround((move & 1) != 0);
            status.horizontalCollision((move & 2) != 0);
        }));
    }

    public void tickEnd() {
        label("tick end", connection.send(Play.Serverbound.CLIENT_TICK_END, _ -> {}));
    }

    public void pong(int id) {
        label("pong " + id, connection.send(Play.Serverbound.PONG, pong -> pong.id(id)));
    }

    public void leavePlay() {
        connection.sendToClient(Play.Clientbound.START_CONFIGURATION, _ -> {});
        label("leave play", connection.send(Play.Serverbound.CONFIGURATION_ACKNOWLEDGED, _ -> {}));
    }

    public void label(String label, byte[] packet) {
        labels.put(Arrays.toString(packet), label);
    }

    public List<String> named(List<byte[]> packets) {
        List<String> named = new ArrayList<>(packets.size());
        for (byte[] packet : packets) {
            named.add(labels.getOrDefault(Arrays.toString(packet), "unnamed"));
        }
        return named;
    }
}
