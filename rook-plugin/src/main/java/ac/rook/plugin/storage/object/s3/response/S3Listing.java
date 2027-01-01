/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.response;

import ac.rook.plugin.storage.object.ObjectInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

// one page of a list. The next token is empty on the last one
public record S3Listing(List<ObjectInfo> objects, List<String> folders, String next) {

    // the prefix is not part of the keys it returns
    public static S3Listing read(byte[] body, String prefix) throws IOException {
        S3Xml response = S3Xml.read(new String(body, StandardCharsets.UTF_8));
        List<ObjectInfo> objects = new ArrayList<>();
        try {
            for (S3Xml each : response.all("Contents")) {
                objects.add(new ObjectInfo(
                        key(each.text("Key"), prefix),
                        Long.parseLong(each.text("Size")),
                        Instant.parse(each.text("LastModified"))));
            }
        } catch (NumberFormatException | DateTimeParseException damaged) {
            throw new IOException("S3 returned an invalid list", damaged);
        }
        List<String> folders = new ArrayList<>();
        for (S3Xml each : response.all("CommonPrefixes")) {
            folders.add(name(key(each.text("Prefix"), prefix)));
        }
        boolean truncated = response.text("IsTruncated").equals("true");
        String next = truncated ? response.text("NextContinuationToken") : "";
        if (truncated && next.isEmpty()) {
            throw new IOException("S3 returned an incomplete list");
        }
        return new S3Listing(objects, folders, next);
    }

    private static String key(String listed, String prefix) throws IOException {
        if (!listed.startsWith(prefix)) {
            throw new IOException("S3 listed a file outside " + prefix);
        }
        return listed.substring(prefix.length());
    }

    private static String name(String folder) {
        String path = folder.endsWith("/") ? folder.substring(0, folder.length() - 1) : folder;
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
