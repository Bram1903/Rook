/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.codec;

import lombok.Getter;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.ref.Cleaner;
import java.util.Optional;

@SuppressWarnings("restricted")
public final class SystemZstd {

    private static final String[] LIBRARIES = {
        "libzstd.so.1", "libzstd.so", "libzstd.1.dylib", "libzstd.dll", "zstd.dll"
    };
    private static final long MIN_VERSION = 10400; // the context calls used here are all older than 1.4.0
    private static final Cleaner CLEANER = Cleaner.create();

    private final MethodHandle createCCtx;
    private final MethodHandle freeCCtx;
    private final MethodHandle createDCtx;
    private final MethodHandle freeDCtx;
    private final MethodHandle compressBound;
    private final MethodHandle compress;
    private final MethodHandle decompress;
    private final MethodHandle isError;

    @Getter
    private final String version;

    private final ThreadLocal<Contexts> contexts = ThreadLocal.withInitial(this::contexts);

    private SystemZstd(SymbolLookup library, String version) {
        Linker linker = Linker.nativeLinker();
        MemoryLayout size = linker.canonicalLayouts().get("size_t");
        Linker.Option heapArrays = Linker.Option.critical(true);
        FunctionDescriptor freed = FunctionDescriptor.of(size, ValueLayout.ADDRESS);
        FunctionDescriptor created = FunctionDescriptor.of(ValueLayout.ADDRESS);

        this.createCCtx = linker.downcallHandle(find(library, "ZSTD_createCCtx"), created);
        this.freeCCtx = linker.downcallHandle(find(library, "ZSTD_freeCCtx"), freed);
        this.createDCtx = linker.downcallHandle(find(library, "ZSTD_createDCtx"), created);
        this.freeDCtx = linker.downcallHandle(find(library, "ZSTD_freeDCtx"), freed);
        this.compressBound =
                linker.downcallHandle(find(library, "ZSTD_compressBound"), FunctionDescriptor.of(size, size));
        this.compress = linker.downcallHandle(
                find(library, "ZSTD_compressCCtx"),
                FunctionDescriptor.of(
                        size,
                        ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS,
                        size,
                        ValueLayout.ADDRESS,
                        size,
                        ValueLayout.JAVA_INT),
                heapArrays);
        this.decompress = linker.downcallHandle(
                find(library, "ZSTD_decompressDCtx"),
                FunctionDescriptor.of(size, ValueLayout.ADDRESS, ValueLayout.ADDRESS, size, ValueLayout.ADDRESS, size),
                heapArrays);
        this.isError =
                linker.downcallHandle(find(library, "ZSTD_isError"), FunctionDescriptor.of(ValueLayout.JAVA_INT, size));
        this.version = version;
    }

    public static Optional<SystemZstd> find() {
        for (String name : LIBRARIES) {
            try {
                SymbolLookup library = SymbolLookup.libraryLookup(name, Arena.global());
                long number = versionNumber(library);
                if (number >= MIN_VERSION) {
                    return Optional.of(new SystemZstd(library, versionText(number)));
                }
            } catch (IllegalArgumentException absent) {
                continue;
            } catch (Throwable unusable) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    public long compressBound(long length) {
        try {
            return (long) compressBound.invokeExact(length);
        } catch (Throwable failed) {
            throw failure(failed);
        }
    }

    public long compress(MemorySegment into, MemorySegment from, int level) {
        try {
            return checked((long) compress.invokeExact(
                    contexts.get().compressing(), into, into.byteSize(), from, from.byteSize(), level));
        } catch (Throwable failed) {
            throw failure(failed);
        }
    }

    public long decompress(MemorySegment into, MemorySegment from) {
        try {
            return checked((long) decompress.invokeExact(
                    contexts.get().decompressing(), into, into.byteSize(), from, from.byteSize()));
        } catch (Throwable failed) {
            throw failure(failed);
        }
    }

    private long checked(long result) throws Throwable {
        if ((int) isError.invokeExact(result) != 0) {
            throw new IllegalStateException("zstd failed with code " + result);
        }
        return result;
    }

    private Contexts contexts() {
        try {
            MemorySegment compressing = (MemorySegment) createCCtx.invokeExact();
            MemorySegment decompressing = (MemorySegment) createDCtx.invokeExact();
            if (compressing.address() == 0 || decompressing.address() == 0) {
                throw new IllegalStateException("Failed to create a zstd context");
            }
            Contexts contexts = new Contexts(compressing, decompressing);
            CLEANER.register(contexts, () -> free(compressing, decompressing));
            return contexts;
        } catch (Throwable failed) {
            throw failure(failed);
        }
    }

    private void free(MemorySegment compressing, MemorySegment decompressing) {
        try {
            // invokeExact needs the size_t each returns taken
            long compressingFreed = (long) freeCCtx.invokeExact(compressing);
            long decompressingFreed = (long) freeDCtx.invokeExact(decompressing);
        } catch (Throwable ignored) {
        }
    }

    private static long versionNumber(SymbolLookup library) throws Throwable {
        return (int) Linker.nativeLinker()
                .downcallHandle(find(library, "ZSTD_versionNumber"), FunctionDescriptor.of(ValueLayout.JAVA_INT))
                .invokeExact();
    }

    private static String versionText(long number) {
        return number / 10000 + "." + number / 100 % 100 + "." + number % 100;
    }

    private static MemorySegment find(SymbolLookup library, String symbol) {
        return library.find(symbol).orElseThrow(() -> new IllegalArgumentException("Missing " + symbol));
    }

    private static RuntimeException failure(Throwable failed) {
        if (failed instanceof Error error) {
            throw error;
        }
        return failed instanceof RuntimeException runtime ? runtime : new IllegalStateException(failed);
    }

    private record Contexts(MemorySegment compressing, MemorySegment decompressing) {}
}
