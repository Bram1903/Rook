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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TablesPool {

    public List<Table> read(byte[] bytes, String[] names) {
        ByteReader reader = new ByteReader(bytes, "tables.pool");
        FileFormat.TABLES_POOL.readFrom(reader);
        RunReader runs = new RunReader(reader);
        int count = reader.readCount();
        List<Table> tables = new ArrayList<>(count);
        Set<String> seen = new HashSet<>();
        for (int number = 0; number < count; number++) {
            String name = names[reader.readReference(names.length)];
            if (!seen.add(name)) {
                throw reader.malformed("holds the table " + name + " twice");
            }
            tables.add(new Table(number, name, entries(reader, runs.read(names.length), names, name)));
        }
        reader.requireEnd();
        return List.copyOf(tables);
    }

    private static String[] entries(ByteReader reader, int[] references, String[] names, String table) {
        String[] entries = new String[references.length];
        for (int entry = 0; entry < references.length; entry++) {
            if (references[entry] < 0) {
                throw reader.malformed("has an entry of table " + table + " with no name");
            }
            entries[entry] = names[references[entry]];
        }
        return entries;
    }
}
