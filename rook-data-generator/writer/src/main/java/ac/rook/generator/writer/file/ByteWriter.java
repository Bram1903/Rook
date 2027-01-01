package ac.rook.generator.writer.file;

import ac.rook.protocol.data.file.FileFormat;

import java.io.ByteArrayOutputStream;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

public final class ByteWriter {
    private static final int SEGMENT_BITS = 7;
    private static final int SEGMENT = 0x7F;
    private static final int CONTINUES = 0x80;

    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

    public ByteWriter(FileFormat format) {
        writeByte(format.code());
    }

    public ByteWriter writeByte(int value) {
        bytes.write(value);
        return this;
    }

    public ByteWriter writeVarInt(int value) {
        int rest = value;
        while ((rest & ~SEGMENT) != 0) {
            bytes.write(rest & SEGMENT | CONTINUES);
            rest >>>= SEGMENT_BITS;
        }
        bytes.write(rest);
        return this;
    }

    public ByteWriter writeFloat(float value) {
        return writeInt(Float.floatToRawIntBits(value));
    }

    public ByteWriter writeDouble(double value) {
        long bits = Double.doubleToRawLongBits(value);
        return writeInt((int) (bits >>> Integer.SIZE)).writeInt((int) bits);
    }

    public ByteWriter writeBytes(byte[] value) {
        writeVarInt(value.length);
        bytes.writeBytes(value);
        return this;
    }

    public ByteWriter writeRuns(List<Integer> values) {
        List<Run> runs = Run.of(values);
        writeVarInt(runs.size());
        for (Run run : runs) {
            run.write(this);
        }
        return this;
    }

    public <T> ByteWriter writeAll(Collection<T> values, BiConsumer<ByteWriter, T> each) {
        writeVarInt(values.size());
        values.forEach(value -> each.accept(this, value));
        return this;
    }

    public byte[] toByteArray() {
        return bytes.toByteArray();
    }

    private ByteWriter writeInt(int value) {
        for (int shift = Integer.SIZE - Byte.SIZE; shift >= 0; shift -= Byte.SIZE) {
            bytes.write(value >>> shift);
        }
        return this;
    }
}
