package ac.rook.generator.extractor.registry;

import ac.rook.generator.extracted.Bytes;
import ac.rook.generator.extracted.registry.NeededRegistries;
import ac.rook.generator.extractor.game.Names;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.nbt.NbtOps;

import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

final class Definitions {
    private final RegistryAccess access;

    Definitions(RegistryAccess access) {
        this.access = access;
    }

    // for a client that knows no pack vanilla writes every entry whole, in the order of its ids
    SortedMap<String, List<Bytes>> extract() {
        SortedMap<String, List<Bytes>> definitions = new TreeMap<>();
        SortedNbt nbt = new SortedNbt();
        RegistrySynchronization.packRegistries(
                access.createSerializationContext(NbtOps.INSTANCE), access, Set.of(), (key, entries) -> {
                    if (NeededRegistries.DEFINED.contains(Names.of(key))) {
                        definitions.put(
                                "registry/" + Names.of(key),
                                entries.stream()
                                        .map(entry -> nbt.write(entry.data().orElseThrow()))
                                        .toList());
                    }
                });
        return definitions;
    }
}
