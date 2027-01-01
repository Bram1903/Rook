/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool;

import ac.rook.protocol.data.Table;
import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.registry.tag.Tag;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TagsPool {

    public List<RegistryTags> read(byte[] bytes, String[] names, List<Table> tables) {
        ByteReader reader = new ByteReader(bytes, "tags.pool");
        FileFormat.TAGS_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);
        Tag[] tags = new Tag[reader.readCount()];
        for (int index = 0; index < tags.length; index++) {
            tags[index] = readTag(reader, runs, names, tables);
        }
        List<RegistryTags> lists = new ArrayList<>();
        int listCount = reader.readCount();
        for (int index = 0; index < listCount; index++) {
            lists.add(readList(reader, tags));
        }
        reader.requireEnd();
        return List.copyOf(lists);
    }

    private static Tag readTag(ByteReader reader, RunReader runs, String[] names, List<Table> tables) {
        Table registry = tables.get(reader.readReference(tables.size()));
        String name = names[reader.readReference(names.length)];
        int[] members = runs.read(registry.size());
        int previous = -1;
        for (int member : members) {
            if (member <= previous) {
                throw reader.malformed("lists the members of " + registry + "#" + name + " out of rising order");
            }
            previous = member;
        }
        return new Tag(name, registry, members);
    }

    private static RegistryTags readList(ByteReader reader, Tag[] tags) {
        int count = reader.readCount();
        if (count == 0) {
            throw reader.malformed("holds a list of no tags");
        }
        List<Tag> listed = new ArrayList<>(count);
        Set<String> seen = new HashSet<>();
        for (int index = 0; index < count; index++) {
            Tag tag = tags[reader.readReference(tags.length)];
            if (!listed.isEmpty() && tag.registry() != listed.getFirst().registry()) {
                throw reader.malformed("lists the tag " + tag + " among the tags of another registry");
            }
            if (!seen.add(tag.name())) {
                throw reader.malformed("lists the tag " + tag + " twice");
            }
            listed.add(tag);
        }
        return new RegistryTags(listed.getFirst().registry(), listed);
    }
}
