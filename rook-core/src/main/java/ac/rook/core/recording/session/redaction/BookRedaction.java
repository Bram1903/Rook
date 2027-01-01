/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.core.recording.limit.LargePacketLimit;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.entity.data.SetEquipment;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEntityData;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.level.chunk.blockentity.BlockEntityInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

final class BookRedaction {

    private BookRedaction() {}

    static void collect(Map<PacketType<?>, PacketChange> changes) {
        add(changes, Play.Clientbound.CONTAINER_SET_CONTENT, BookRedaction::changed);
        add(changes, Play.Clientbound.CONTAINER_SET_SLOT, slot -> withoutPages(slot.item(), slot::item));
        add(changes, Play.Clientbound.SET_CURSOR_ITEM, cursor -> withoutPages(cursor.item(), cursor::item));
        add(changes, Play.Clientbound.SET_PLAYER_INVENTORY, slot -> withoutPages(slot.item(), slot::item));
        add(changes, Play.Clientbound.BLOCK_ENTITY_DATA, BookRedaction::changed);
        add(changes, Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT, BookRedaction::changed);
        add(changes, Play.Clientbound.SET_ENTITY_DATA, data -> data.mapStacks(BookPages::without));
        add(changes, Play.Clientbound.SET_EQUIPMENT, BookRedaction::changed);
    }

    // a packet with pages is not small
    private static <P extends Packet> void add(
            Map<PacketType<?>, PacketChange> changes, PacketType<P> type, Predicate<P> pages) {
        PacketChange change = PacketChange.of(type, pages);
        changes.put(
                type,
                (proxy, packet) -> packet.length() > LargePacketLimit.SMALL_BYTES && change.applyTo(proxy, packet));
    }

    private static boolean withoutPages(ItemStack item, Consumer<ItemStack> change) {
        boolean changed = BookPages.in(item);
        if (changed) {
            change.accept(BookPages.without(item));
        }
        return changed;
    }

    private static boolean changed(ContainerSetContent content) {
        boolean changed = BookPages.in(content.items()) || BookPages.in(content.carriedItem());
        if (changed) {
            content.items(BookPages.without(content.items()));
            content.carriedItem(BookPages.without(content.carriedItem()));
        }
        return changed;
    }

    private static boolean changed(BlockEntityData packet) {
        CompoundTag tag = packet.tag();
        if (tag == null || !BookPages.in(tag)) {
            return false;
        }
        packet.tag(BookPages.without(tag));
        return true;
    }

    private static boolean changed(LevelChunkWithLight chunk) {
        if (!chunk.blockEntitiesName(BookPages.NAME_PART)) {
            return false;
        }
        List<BlockEntityInfo> blockEntities = chunk.blockEntities();
        List<BlockEntityInfo> changed = null;
        for (int index = 0; index < blockEntities.size(); index++) {
            BlockEntityInfo blockEntity = blockEntities.get(index);
            CompoundTag tag = blockEntity.tag();
            if (tag == null || !BookPages.in(tag)) {
                continue;
            }
            if (changed == null) {
                changed = new ArrayList<>(blockEntities);
            }
            changed.set(
                    index,
                    new BlockEntityInfo(blockEntity.position(), blockEntity.blockEntityType(), BookPages.without(tag)));
        }
        if (changed == null) {
            return false;
        }
        chunk.blockEntities(changed);
        return true;
    }

    private static boolean changed(SetEquipment equipment) {
        boolean changed = false;
        for (EquipmentSlot slot : List.copyOf(equipment.slots())) {
            ItemStack item = equipment.item(slot);
            if (item != null && BookPages.in(item)) {
                equipment.item(slot, BookPages.without(item));
                changed = true;
            }
        }
        return changed;
    }
}
