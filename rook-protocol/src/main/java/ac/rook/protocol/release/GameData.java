/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.table.ProtocolPackets;
import ac.rook.protocol.packet.type.PacketFlow;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.packet.type.Phase;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.protocol.ProtocolRegistries;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.attribute.AttributeRanges;
import ac.rook.protocol.world.entity.attribute.DefaultAttributes;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import ac.rook.protocol.world.entity.dimensions.EntityDimensionsContext;
import ac.rook.protocol.world.entity.dimensions.Seat;
import ac.rook.protocol.world.entity.dimensions.TypeDimensions;
import ac.rook.protocol.world.entity.dimensions.attachment.ProtocolAttachments;
import ac.rook.protocol.world.inventory.MenuLayout;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.ProtocolStacks;
import ac.rook.protocol.world.item.stack.StackMining;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class GameData {
    private static final String PLACED_BLOCK = "item/placed_block";
    private static final String PLACED_WALL_BLOCK = "item/placed_wall_block";

    private final ProtocolTables tables;
    private final ProtocolRegistries registries;
    private final ProtocolStacks stacks;
    private final ProtocolAttachments attachments;
    private final StackMining mining;
    private volatile @Nullable ProtocolPackets packets;

    public GameData(ProtocolTables tables, ProtocolRegistries registries, ProtocolStacks stacks) {
        this.tables = tables;
        this.registries = registries;
        this.stacks = stacks;
        this.attachments = new ProtocolAttachments(tables.entityDimensions(), tables.protocol());
        this.mining = new StackMining(registries.registry(Registries.BLOCK));
    }

    public int packetId(PacketType<?> type) {
        return packets().id(type);
    }

    public @Nullable PacketType<?> packetType(Phase phase, PacketFlow flow, int id) {
        return packets().type(phase, flow, id);
    }

    private ProtocolPackets packets() {
        ProtocolPackets created = packets;
        if (created == null) {
            created = new ProtocolPackets(new PacketTables(), tables);
            packets = created;
        }
        return created;
    }

    public ProtocolTables tables() {
        return tables;
    }

    public ProtocolRegistries registries() {
        return registries;
    }

    public BlockStates blockStates() {
        return tables.blocks();
    }

    public AttributeRanges attributeRanges() {
        return tables.attributeRanges();
    }

    public boolean isOfKind(EntityType entityType, EntityKind kind) {
        return tables.entityData().isOfKind(entityType, kind);
    }

    public DefaultAttributes defaultAttributes() {
        return tables.defaultAttributes();
    }

    public @Nullable MenuLayout menuLayout(MenuType menuType) {
        return tables.menuLayout(menuType);
    }

    public MenuLayout inventoryMenuLayout() {
        return tables.inventoryMenuLayout();
    }

    public @Nullable EntityDimensions dimensions(EntityType entityType, Pose pose, EntityDimensionsContext context) {
        return tables.entityDimensions().dimensions(entityType, pose, context);
    }

    public @Nullable Box boundingBox(
            EntityType entityType, Pose pose, EntityDimensionsContext context, double x, double y, double z) {
        return tables.entityDimensions().boundingBox(entityType, pose, context, x, y, z);
    }

    public @Nullable Vector3d passengerAttachment(
            EntityType entityType, Pose pose, EntityDimensionsContext context, Seat seat) {
        return attachments.passenger(entityType, pose, context, seat);
    }

    public @Nullable Vector3d vehicleAttachment(
            EntityType entityType, Pose pose, EntityDimensionsContext context, float vehicleWidth) {
        return attachments.vehicle(entityType, pose, context, vehicleWidth);
    }

    public int updateInterval(EntityType entityType) {
        TypeDimensions type = tables.entityDimensions().type(entityType);
        return type != null ? type.updateInterval() : 0;
    }

    public <E extends RegistryEntry> Registry<E> registry(RegistryKey<E> key) {
        return registries.registry(key);
    }

    public @Nullable ItemStack itemStack(ItemType itemType, int count) {
        return stacks.stack(itemType, count);
    }

    public List<BlockType> placedBlocks(ItemType itemType) {
        int itemId = registries.registry(Registries.ITEM).idOf(itemType);
        BlockType placed = itemId < 0 ? null : placed(PLACED_BLOCK, itemId);
        if (placed == null) {
            return List.of();
        }
        BlockType placedOnAWall = placed(PLACED_WALL_BLOCK, itemId);
        return placedOnAWall == null ? List.of(placed) : List.of(placed, placedOnAWall);
    }

    private @Nullable BlockType placed(String table, int itemId) {
        String block = tables.hasTable(table) ? tables.table(table).name(itemId) : null;
        return block == null ? null : new BlockType(Identifier.parse(block));
    }

    public float destroySpeed(ItemStack stack, BlockState state) {
        return mining.destroySpeed(stack, ownState(state));
    }

    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return mining.isCorrectToolForDrops(stack, ownState(state));
    }

    private BlockState ownState(BlockState state) {
        BlockStates blocks = tables.blocks();
        BlockState own = blocks.byId(blocks.idOf(state));
        if (own == null) {
            throw new IllegalArgumentException("No state like " + state + " in this release");
        }
        return own;
    }
}
