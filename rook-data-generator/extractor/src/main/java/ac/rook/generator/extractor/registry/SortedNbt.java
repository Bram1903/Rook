package ac.rook.generator.extractor.registry;

import ac.rook.generator.extracted.Bytes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.io.ByteArrayOutputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;
import java.util.TreeSet;

// some compounds are filled from maps whose order changes with each run, so their names are written sorted
final class SortedNbt {

    Bytes write(Tag tag) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(tag.getId());
            writePayload(tag, out);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return new Bytes(bytes.toByteArray());
    }

    private void writePayload(Tag tag, DataOutput out) throws IOException {
        switch (tag) {
            case CompoundTag compound -> writeCompound(compound, out);
            case ListTag list when !list.isEmpty() -> writeList(list, out);
            default -> tag.write(out);
        }
    }

    private void writeCompound(CompoundTag compound, DataOutput out) throws IOException {
        //? if >=1.21.5 {
        TreeSet<String> names = new TreeSet<>(compound.keySet());
        //?} else {
        /*TreeSet<String> names = new TreeSet<>(compound.getAllKeys());
        *///?}
        for (String name : names) {
            Tag value = Objects.requireNonNull(compound.get(name));
            out.writeByte(value.getId());
            out.writeUTF(name);
            writePayload(value, out);
        }
        out.writeByte(Tag.TAG_END);
    }

    private void writeList(ListTag list, DataOutput out) throws IOException {
        byte type = list.getFirst().getId();
        out.writeByte(type);
        out.writeInt(list.size());
        for (Tag element : list) {
            if (element.getId() != type) {
                throw new IllegalStateException("A list of more than one type: " + list);
            }
            writePayload(element, out);
        }
    }
}
