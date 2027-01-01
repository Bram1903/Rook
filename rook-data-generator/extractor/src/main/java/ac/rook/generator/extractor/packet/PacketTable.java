package ac.rook.generator.extractor.packet;

import ac.rook.generator.extractor.game.Names;
import net.minecraft.network.protocol.PacketType;

import java.util.ArrayList;
import java.util.List;

record PacketTable(List<String> names) {

    PacketTable() {
        this(new ArrayList<>());
    }

    void add(PacketType<?> type, int id) {
        if (id != names.size()) {
            throw new IllegalStateException(type + " has the id " + id + " after " + names.size() + " packets");
        }
        names.add(Names.of(type.id()));
    }
}
