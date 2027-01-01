/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.type;

import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class PacketReads {

    private static final Map<String, PacketType<?>> TYPES = typesByClass();
    private static final String LADDER = internalName(MitigationLadder.class);
    private static final String ANY_PACKET = ServerboundPacket.class.descriptorString();

    private final Set<PacketType<?>> found = new HashSet<>();
    private final Set<String> read = new HashSet<>();

    private PacketReads() {}

    static Set<PacketType<?>> of(PacketCheck<?> check) {
        for (Method method : check.getClass().getDeclaredMethods()) {
            if (method.getName().equals("packet") && !method.isBridge()) {
                PacketType<?> only = TYPES.get(internalName(method.getParameterTypes()[1]));
                if (only != null) {
                    return Set.of(only);
                }
            }
        }
        PacketReads reads = new PacketReads();
        reads.readMethod(internalName(check.getClass()), "packet");
        return reads.found;
    }

    private void readMethod(String owner, String name) {
        if (!read.add(owner + "." + name)) {
            return;
        }
        for (MethodModel method : ClassFile.of().parse(bytes(owner)).methods()) {
            if (method.methodName().equalsString(name)) {
                method.code().ifPresent(code -> code.forEach(this::readCode));
            }
        }
    }

    private void readCode(CodeElement element) {
        switch (element) {
            case TypeCheckInstruction check -> reads(check.type());
            case InvokeDynamicInstruction patternSwitch ->
                patternSwitch.invokedynamic().bootstrap().arguments().forEach(argument -> {
                    if (argument instanceof ClassEntry label) {
                        reads(label);
                    }
                });
            case InvokeInstruction call
            when handsOnThePacket(call) ->
                readMethod(call.owner().asInternalName(), call.name().stringValue());
            default -> {}
        }
    }

    private void reads(ClassEntry label) {
        PacketType<?> type = TYPES.get(label.asInternalName());
        if (type != null) {
            found.add(type);
        }
    }

    // a ladder only names what to mitigate for the packet
    private static boolean handsOnThePacket(InvokeInstruction call) {
        String owner = call.owner().asInternalName();
        return owner.startsWith("ac/rook/")
                && !owner.equals(LADDER)
                && call.type().stringValue().contains(ANY_PACKET);
    }

    private static byte[] bytes(String owner) {
        try (InputStream file = PacketReads.class.getResourceAsStream("/" + owner + ".class")) {
            return file.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, PacketType<?>> typesByClass() {
        Map<String, PacketType<?>> types = new HashMap<>();
        try {
            for (Field field : Play.Serverbound.class.getFields()) {
                if (field.get(null) instanceof PacketType<?> type
                        && field.getGenericType() instanceof ParameterizedType generic
                        && generic.getActualTypeArguments()[0] instanceof Class<?> packet
                        && packet != ServerboundPacket.class) {
                    types.put(internalName(packet), type);
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        return types;
    }

    private static String internalName(Class<?> type) {
        return type.getName().replace('.', '/');
    }
}
