package ac.rook.generator.extractor.packet;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.handshake.HandshakeProtocols;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.network.protocol.status.StatusProtocols;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public final class Packets {
    private final SortedMap<String, List<String>> tables = new TreeMap<>();

    public SortedMap<String, List<String>> tables() {
        add(HandshakeProtocols.SERVERBOUND_TEMPLATE);
        add(StatusProtocols.SERVERBOUND_TEMPLATE);
        add(StatusProtocols.CLIENTBOUND_TEMPLATE);
        add(LoginProtocols.SERVERBOUND_TEMPLATE);
        add(LoginProtocols.CLIENTBOUND_TEMPLATE);
        add(ConfigurationProtocols.SERVERBOUND_TEMPLATE);
        add(ConfigurationProtocols.CLIENTBOUND_TEMPLATE);
        add(GameProtocols.SERVERBOUND_TEMPLATE);
        add(GameProtocols.CLIENTBOUND_TEMPLATE);
        return tables;
    }

    //? if >=1.21.5 {
    private void add(ProtocolInfo.DetailsProvider template) {
        ProtocolInfo.Details protocol = template.details();
        protocol.listPackets(table(protocol.id(), protocol.flow())::add);
    }
    //?} else {
    /*private void add(ProtocolInfo.Unbound<?, ?> protocol) {
        protocol.listPackets(table(protocol.id(), protocol.flow())::add);
    }
    *///?}

    private PacketTable table(ConnectionProtocol phase, PacketFlow flow) {
        PacketTable table = new PacketTable();
        tables.put("packet/" + phase.id() + "/" + flow.id(), table.names());
        return table;
    }
}
