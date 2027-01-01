package ac.rook.generator.extracted.file;

import ac.rook.generator.extracted.ExtractedRelease;
import org.jspecify.annotations.Nullable;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

public final class ReleaseReader {

    public ExtractedRelease read(Path file) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            return (ExtractedRelease) Objects.requireNonNull(read(ExtractedRelease.class, in));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + file, exception);
        }
    }

    private @Nullable Object read(Type type, DataInputStream in) throws IOException {
        if (!in.readBoolean()) {
            return null;
        }
        Class<?> raw = ValueTypes.raw(type);
        if (raw == boolean.class) {
            return in.readBoolean();
        }
        if (raw == int.class || raw == Integer.class) {
            return in.readInt();
        }
        if (raw == float.class) {
            return in.readFloat();
        }
        if (raw == double.class) {
            return in.readDouble();
        }
        if (raw == String.class) {
            return new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8);
        }
        if (raw == byte[].class) {
            return in.readNBytes(in.readInt());
        }
        if (raw == List.class) {
            return readList(ValueTypes.argument(type, 0), in);
        }
        return raw == SortedMap.class ? readMap(type, in) : readRecord(raw, in);
    }

    private List<@Nullable Object> readList(Type element, DataInputStream in) throws IOException {
        int size = in.readInt();
        List<@Nullable Object> list = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            list.add(read(element, in));
        }
        return Collections.unmodifiableList(list);
    }

    private SortedMap<Object, @Nullable Object> readMap(Type type, DataInputStream in) throws IOException {
        List<@Nullable Object> keys = readList(ValueTypes.argument(type, 0), in);
        List<@Nullable Object> values = readList(ValueTypes.argument(type, 1), in);
        SortedMap<Object, @Nullable Object> map = new TreeMap<>();
        for (int index = 0; index < keys.size(); index++) {
            map.put(Objects.requireNonNull(keys.get(index)), values.get(index));
        }
        return Collections.unmodifiableSortedMap(map);
    }

    private Object readRecord(Class<?> type, DataInputStream in) throws IOException {
        RecordComponent[] components = type.getRecordComponents();
        @Nullable Object[] values = new Object[components.length];
        for (int index = 0; index < components.length; index++) {
            values[index] = read(components[index].getGenericType(), in);
        }
        return ValueTypes.create(type, components, values);
    }
}
