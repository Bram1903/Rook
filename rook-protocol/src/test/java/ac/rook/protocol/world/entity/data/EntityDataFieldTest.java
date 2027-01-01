/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.data.field.entity.Entity;
import ac.rook.protocol.world.entity.data.serializer.SerializerCodecs;
import ac.rook.protocol.world.entity.data.value.EntityDataCodecs;
import ac.rook.protocol.world.entity.data.value.ValueCodec;
import ac.rook.protocol.world.entity.data.value.ValueCodecs;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class EntityDataFieldTest {

    @Test
    void isSentAsItIsDeclared() throws Exception {
        List<EntityDataField<?>> fields = declared();
        List<String> wrong = new ArrayList<>();
        List<EntityDataField<?>> neverSent = new ArrayList<>(fields);
        for (Release release : Release.all()) {
            ValueCodecs codecs = codecs(release);
            for (EntityDataField<?> field : fields) {
                ValueCodec<?> codec = codecs.codec(field);
                if (codec != null) {
                    neverSent.remove(field);
                    if (codec.type() != field.type()) {
                        wrong.add(field + " is a " + codec.type().getSimpleName() + " on " + release);
                    }
                }
            }
        }

        assertThat(fields).hasSizeGreaterThan(100);
        assertThat(neverSent).isEmpty();
        assertThat(wrong).isEmpty();
    }

    private static ValueCodecs codecs(Release release) {
        GameData data = HeadlessProtocol.data(release);
        ProtocolTables tables = data.tables();
        ProtocolIds ids = new ProtocolIds(
                tables.protocol(),
                data.registries(),
                tables.blocks(),
                tables.components(),
                tables.entityData(),
                tables.paletteBits());
        return new EntityDataCodecs(ids, new SerializerCodecs()).fields();
    }

    private static List<EntityDataField<?>> declared() throws Exception {
        List<EntityDataField<?>> declared = new ArrayList<>();
        Path classes = Path.of(
                Entity.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (Stream<Path> files = Files.walk(classes.resolve("ac/rook/protocol/world/entity/data/field"))) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = classes.relativize(file)
                        .toString()
                        .replace(file.getFileSystem().getSeparator(), ".");
                for (Field field : Class.forName(name.substring(0, name.length() - ".class".length()))
                        .getFields()) {
                    if (field.getType() == EntityDataField.class) {
                        declared.add((EntityDataField<?>) field.get(null));
                    }
                }
            }
        }
        return declared;
    }
}
