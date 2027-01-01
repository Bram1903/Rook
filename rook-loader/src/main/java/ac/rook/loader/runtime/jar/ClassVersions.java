/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime.jar;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class ClassVersions {

    private static final int MAGIC = 0xCAFEBABE;
    private static final String CLASS_SUFFIX = ".class";
    private static final String VERSIONED = "META-INF/";
    private static final String MODULE_INFO = "module-info.class";

    // a class file's major version is the feature release that compiled it plus 44, Java 25 writing 69
    private static final int FIRST_FEATURE_MAJOR = 44;

    private ClassVersions() {}

    // every class the jar holds, not only its first, since a shaded library's classes may be older than Rook's own
    static boolean loadable(Path jar) throws IOException {
        int newest = Runtime.version().feature() + FIRST_FEATURE_MAJOR;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!isClass(entry.getName())) {
                    continue;
                }
                try (InputStream in = zip.getInputStream(entry)) {
                    if (majorVersion(in) > newest) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isClass(String name) {
        return name.endsWith(CLASS_SUFFIX) && !name.startsWith(VERSIONED) && !name.endsWith(MODULE_INFO);
    }

    private static int majorVersion(InputStream in) throws IOException {
        DataInputStream data = new DataInputStream(in);
        if (data.readInt() != MAGIC) {
            throw new IOException("Invalid class file");
        }
        data.readUnsignedShort();
        return data.readUnsignedShort();
    }
}
