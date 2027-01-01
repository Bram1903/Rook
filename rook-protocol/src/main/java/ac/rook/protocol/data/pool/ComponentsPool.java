/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.data.pool;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.data.Table;
import ac.rook.protocol.data.file.ByteReader;
import ac.rook.protocol.data.file.FileFormat;
import ac.rook.protocol.data.run.RunReader;
import ac.rook.protocol.world.item.component.defaults.DefaultComponents;

public final class ComponentsPool {

    public DefaultComponents read(byte[] bytes, Table components) {
        ByteReader reader = new ByteReader(bytes, "components.pool");
        FileFormat.COMPONENTS_POOL.readFrom(reader);
        int valueCount = reader.readCount();
        int[] starts = new int[valueCount];
        int[] componentOfValue = new int[valueCount];
        Buffer values = new Buffer();
        for (int value = 0; value < valueCount; value++) {
            componentOfValue[value] = reader.readReference(components.size());
            starts[value] = values.length();
            byte[] read = reader.readBytes();
            for (int index = 0; index < read.length; index++) {
                values.putByte(starts[value] + index, read[index]);
            }
        }
        RunReader runs = new RunReader(reader);
        int[][] lists = new int[reader.readCount()][];
        for (int list = 0; list < lists.length; list++) {
            lists[list] = runs.read(valueCount);
            for (int value : lists[list]) {
                if (value < 0) {
                    throw reader.malformed("has a list of default components with a gap");
                }
            }
        }
        reader.requireEnd();
        return new DefaultComponents(values, starts, componentOfValue, lists);
    }
}
