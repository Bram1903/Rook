package ac.rook.generator.extracted.file;

import ac.rook.generator.extracted.ExtractedRelease;
import org.jspecify.annotations.Nullable;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

public final class ReleaseWriter {

    public void write(ExtractedRelease release, Path file) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
                write(ExtractedRelease.class, release, out);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not write " + file, exception);
        }
    }

    private void write(Type type, @Nullable Object value, DataOutputStream out) throws IOException {
        out.writeBoolean(value != null);
        switch (value) {
            case null -> {}
            case Boolean flag -> out.writeBoolean(flag);
            case Integer number -> out.writeInt(number);
            case Float number -> out.writeFloat(number);
            case Double number -> out.writeDouble(number);
            case String text -> writeBytes(text.getBytes(StandardCharsets.UTF_8), out);
            case byte[] bytes -> writeBytes(bytes, out);
            case List<?> list -> writeList(ValueTypes.argument(type, 0), list, out);
            case SortedMap<?, ?> map -> {
                writeList(ValueTypes.argument(type, 0), List.copyOf(map.keySet()), out);
                writeList(ValueTypes.argument(type, 1), new ArrayList<>(map.values()), out);
            }
            case Record holder -> {
                for (RecordComponent component : holder.getClass().getRecordComponents()) {
                    write(component.getGenericType(), ValueTypes.read(component, holder), out);
                }
            }
            default -> throw new IllegalArgumentException("No way to write a " + type);
        }
    }

    private void writeList(Type element, List<?> list, DataOutputStream out) throws IOException {
        out.writeInt(list.size());
        for (Object each : list) {
            write(element, each, out);
        }
    }

    private static void writeBytes(byte[] bytes, DataOutputStream out) throws IOException {
        out.writeInt(bytes.length);
        out.write(bytes);
    }
}
