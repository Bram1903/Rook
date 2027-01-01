/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.state.GameEvent;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

// what a server may send at any moment: entities, seats, menus with any item, game modes and teleports
final class HostileServer {

    static final int ENTITIES = 8;

    private static final int SOUTH = 3;
    private static final Vector3d STILL = Vector3d.of(0.0, 0.0, 0.0);

    private final Random random;
    private final WorldSession world;
    private final PlaySession session;
    private final int ownId;
    private int teleports;

    HostileServer(Random random, WorldSession world) {
        this.random = random;
        this.world = world;
        this.session = world.session();
        this.ownId = world.player().user().entityId();
    }

    int ownId() {
        return ownId;
    }

    void change() {
        switch (random.nextInt(12)) {
            case 0, 1, 2 -> addEntity(random.nextInt(ENTITIES) + 1);
            case 3 -> remove(random.nextInt(ENTITIES) + 1);
            case 4, 5 -> passengers(random.nextInt(ENTITIES) + 1);
            case 6 -> openMenu();
            case 7 -> contents();
            case 8 -> gameMode();
            case 9 -> teleport();
            case 10 -> motion();
            default -> block();
        }
    }

    private void addEntity(int id) {
        remove(id);
        EntityType type = any(Registries.ENTITY_TYPE);
        session.sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(id);
            add.uuid(new UUID(3, id));
            add.entityType(type);
            add.position(near());
            add.rotation(new Rotation(0.0F, 0.0F));
            add.motion(STILL);
            add.ownerId(type.equals(EntityType.PAINTING) ? SOUTH : ownId); // it hangs on a side of a block
        });
    }

    private void remove(int id) {
        session.sendToClient(Play.Clientbound.REMOVE_ENTITIES, remove -> remove.entityIds(IntList.of(id)));
    }

    private void passengers(int vehicle) {
        IntList passengers = random.nextInt(6) == 0 ? IntList.of() : IntList.of(ownId);
        session.sendToClient(Play.Clientbound.SET_PASSENGERS, packet -> {
            packet.vehicle(vehicle);
            packet.passengers(passengers);
        });
    }

    private void openMenu() {
        MenuType type = any(Registries.MENU);
        session.sendToClient(Play.Clientbound.OPEN_SCREEN, open -> {
            open.containerId(random.nextInt(1, 3));
            open.menuType(type);
            open.title(Text.literal("Menu"));
        });
    }

    private void contents() {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = random.nextInt(95); slot > 0; slot--) {
            ItemType type = any(Registries.ITEM);
            items.add(world.player().user().data().itemStack(type, random.nextInt(1, 3)));
        }
        session.sendToClient(Play.Clientbound.CONTAINER_SET_CONTENT, content -> {
            content.containerId(random.nextInt(3));
            content.stateId(random.nextInt(4));
            content.items(items);
            content.carriedItem(ItemStack.EMPTY);
        });
    }

    private void gameMode() {
        session.sendToClient(Play.Clientbound.GAME_EVENT, event -> {
            event.event(GameEvent.Type.CHANGE_GAME_MODE);
            event.parameter(random.nextInt(4));
        });
    }

    private void teleport() {
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(++teleports);
            teleport.position(Vector3d.of(0.5, 64.0, 0.5));
            teleport.motion(STILL);
            teleport.rotation(new Rotation(0.0F, 0.0F));
            teleport.relatives(Set.of());
        });
    }

    int teleports() {
        return teleports;
    }

    private void motion() {
        int id = random.nextBoolean() ? ownId : random.nextInt(ENTITIES) + 1;
        session.sendToClient(Play.Clientbound.SET_ENTITY_MOTION, motion -> {
            motion.entityId(id);
            motion.motion(Vector3d.of(random.nextGaussian(), random.nextDouble(), random.nextGaussian()));
        });
    }

    private void block() {
        BlockType type = any(Registries.BLOCK);
        world.block(random.nextInt(-2, 4), random.nextInt(62, 67), random.nextInt(-2, 4), type);
    }

    private Vector3d near() {
        return Vector3d.of(random.nextDouble(-2.0, 3.0), 64.0, random.nextDouble(-2.0, 3.0));
    }

    private <E extends RegistryEntry> E any(RegistryKey<E> key) {
        List<E> entries = world.player().user().data().registry(key).entries();
        return entries.get(random.nextInt(entries.size()));
    }
}
