package ac.rook.generator.writer.check;

import ac.rook.generator.extracted.registry.ExtractedRegistries;
import ac.rook.generator.extracted.registry.ExtractedTag;
import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.registry.tag.Tag;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

record RegistryCheck(Expect expect, ProtocolTables read) {

    void check(ExtractedRegistries registries) {
        registries.tables().forEach((name, entries) -> {
            ProtocolTable table = read.table(name);
            expect.equal("the size of " + name, entries.size(), table.size());
            for (int id = 0; id < entries.size(); id++) {
                expect.equal(name + " " + id, entries.get(id), table.name(id));
            }
        });
        registries.tags().forEach(this::check);
    }

    private void check(ExtractedTag extracted) {
        RegistryTags tags = Objects.requireNonNull(read.tags("tag/" + extracted.registry()));
        Tag tag = Objects.requireNonNull(tags.tag(extracted.name()));
        Set<String> members = new HashSet<>();
        for (int index = 0; index < tag.size(); index++) {
            members.add(tags.registry().entry(tag.member(index)));
        }
        expect.equal("the tag " + extracted.name(), Set.copyOf(extracted.members()), members);
    }
}
