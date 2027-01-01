/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime.jar;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class ContractExtractor {

    private static final List<String> PREFIXES = List.of("ac/rook/api/", "ac/rook/boot/");

    private ContractExtractor() {}

    public static Path extract(Path runtime, Path target) throws IOException {
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        int written = 0;

        try (ZipFile source = new ZipFile(runtime.toFile());
                ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temporary))) {
            for (ZipEntry entry : source.stream().toList()) {
                if (entry.isDirectory() || !inContract(entry.getName())) {
                    continue;
                }
                out.putNextEntry(new ZipEntry(entry.getName()));
                copy(source, entry, out);
                out.closeEntry();
                written++;
            }
        }

        if (written == 0) {
            Files.deleteIfExists(temporary);
            throw new IOException("No API or boot classes in " + runtime.getFileName());
        }

        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    private static void copy(ZipFile source, ZipEntry entry, OutputStream out) throws IOException {
        try (var in = source.getInputStream(entry)) {
            in.transferTo(out);
        }
    }

    private static boolean inContract(String name) {
        for (String prefix : PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
