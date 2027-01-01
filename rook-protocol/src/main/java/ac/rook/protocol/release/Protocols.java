/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.data.TableLibrary;
import ac.rook.protocol.data.file.TableFiles;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.packet.codec.PacketConstructors;
import ac.rook.protocol.packet.configuration.ConfigurationPackets;
import ac.rook.protocol.packet.handshake.HandshakePackets;
import ac.rook.protocol.packet.login.LoginPackets;
import ac.rook.protocol.packet.play.PlayPackets;
import ac.rook.protocol.packet.status.StatusPackets;
import ac.rook.protocol.packet.table.PacketCodecTable;
import ac.rook.protocol.packet.table.PacketTables;
import ac.rook.protocol.packet.table.ProtocolPackets;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.registry.entry.RegistryEntries;
import ac.rook.protocol.registry.entry.TypedRegistries;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.registry.protocol.ProtocolRegistries;
import ac.rook.protocol.world.item.ProtocolStacks;
import ac.rook.protocol.world.item.component.codec.ComponentCodecs;

import java.util.List;

public final class Protocols {
    private final TableLibrary library;
    private final List<RegistryEntries<?>> entries;
    private final PacketTables tables = new PacketTables();
    private final PacketConstructors packets = new PacketConstructors();
    private final ComponentCodecs components = new ComponentCodecs();

    public Protocols(TableLibrary library) {
        this.library = library;
        this.entries = new TypedRegistries().entries(library);

        new HandshakePackets().addTo(packets);
        new StatusPackets().addTo(packets);
        new LoginPackets().addTo(packets);
        new ConfigurationPackets().addTo(packets);
        new PlayPackets().addTo(packets);
    }

    public static Protocols load(ClassLoader loader) {
        return new Protocols(new TableLibrary(new TableFiles(loader)));
    }

    public PacketTables tables() {
        return tables;
    }

    public boolean has(Release release, PacketType<?> type) {
        return new ProtocolPackets(tables, library.forProtocol(release.protocol())).id(type) >= 0;
    }

    public GameData gameData(Protocol protocol, LimitedLogger unreadable) {
        ProtocolTables protocolTables = library.forProtocol(protocol);
        ProtocolRegistries registries = new ProtocolRegistries(entries, protocolTables, unreadable);
        ProtocolStacks stacks = new ProtocolStacks(components, ids(protocolTables, registries));
        return new GameData(protocolTables, registries, stacks);
    }

    public GameData withSyncedRegistries(GameData base, List<PackedRegistry> registries, List<PackedTags> tags) {
        ProtocolTables protocolTables = base.tables();
        ProtocolRegistries sent = base.registries().with(registries, tags);
        ProtocolStacks stacks = new ProtocolStacks(components, ids(protocolTables, sent));
        return new GameData(protocolTables, sent, stacks);
    }

    public ProtocolCodecs codecs(GameData gameData) {
        ProtocolTables protocolTables = gameData.tables();
        ProtocolIds ids = ids(protocolTables, gameData.registries());
        ProtocolPackets packetIds = new ProtocolPackets(tables, protocolTables);
        return new ProtocolCodecs(ids, packetIds, new PacketCodecTable(ids, packetIds, packets));
    }

    private static ProtocolIds ids(ProtocolTables protocolTables, ProtocolRegistries registries) {
        return new ProtocolIds(
                protocolTables.protocol(),
                registries,
                protocolTables.blocks(),
                protocolTables.components(),
                protocolTables.entityData(),
                protocolTables.paletteBits());
    }
}
