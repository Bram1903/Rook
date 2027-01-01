/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3;

import ac.rook.core.recording.file.container.FileBytes;
import ac.rook.plugin.storage.config.S3Config;
import ac.rook.plugin.storage.object.ObjectInfo;
import ac.rook.plugin.storage.object.ObjectStore;
import ac.rook.plugin.storage.object.Sha256;
import ac.rook.plugin.storage.object.s3.request.S3Client;
import ac.rook.plugin.storage.object.s3.response.S3Error;
import ac.rook.plugin.storage.object.s3.response.S3Listing;

import java.io.IOException;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

// a bucket of S3 or of anything compatible, with only the requests that all of them have
public final class S3Objects implements ObjectStore {

    private static final int OK = 200;
    private static final int PART = 206;
    private static final int NOT_FOUND = 404;
    private static final int EMPTY_FILE = 416;
    private static final String NO_BUCKET = "NoSuchBucket";
    private static final int MAX_PAGES = 10_000;
    // far more than a network has in one place, and what still fits in memory
    private static final int MAX_LISTED = 5_000_000;

    private final S3Client client;
    private final String prefix;

    // fails where the endpoint is no address
    public S3Objects(S3Config config) {
        this.client = new S3Client(config);
        this.prefix = config.prefix();
    }

    @Override
    public void put(String key, Path file) throws IOException {
        put(key, BodyPublishers.ofFile(file), Sha256.of(file));
    }

    @Override
    public void put(String key, byte[] content) throws IOException {
        put(key, BodyPublishers.ofByteArray(content), Sha256.of(content));
    }

    @Override
    public void move(String key, Path file) throws IOException {
        put(key, file);
        Files.delete(file);
    }

    @Override
    public Optional<byte[]> get(String key) throws IOException {
        HttpResponse<byte[]> start = client.part(key, 0, MAX_READ + 1);
        if (start.statusCode() == EMPTY_FILE) {
            return Optional.of(new byte[0]);
        }
        return found(start) && start.body().length <= MAX_READ ? Optional.of(start.body()) : Optional.empty();
    }

    @Override
    public boolean load(String key, Path target, long maxBytes) throws IOException {
        return found(client.download(key, target, maxBytes));
    }

    @Override
    public Optional<FileBytes> open(String key) throws IOException {
        HttpResponse<byte[]> start = client.part(key, 0, S3Bytes.PART);
        if (start.statusCode() == EMPTY_FILE) {
            return Optional.of(new S3Bytes((_, _) -> new byte[0], 0, new byte[0]));
        }
        if (!found(start)) {
            return Optional.empty();
        }
        return Optional.of(new S3Bytes((from, count) -> readPart(key, from, count), size(start), start.body()));
    }

    @Override
    public void delete(String key) throws IOException {
        found(client.delete(key));
    }

    @Override
    public void list(String start, Predicate<ObjectInfo> each) throws IOException {
        pages(start, false, page -> page.objects().stream().allMatch(each));
    }

    @Override
    public List<String> folders(String folder) throws IOException {
        List<String> folders = new ArrayList<>();
        pages(folder, true, page -> {
            folders.addAll(page.folders());
            return true;
        });
        return folders;
    }

    private void put(String key, BodyPublisher content, String sha256) throws IOException {
        HttpResponse<byte[]> response = client.put(key, content, sha256);
        if (response.statusCode() / 100 != 2) {
            throw S3Error.of(response).exception();
        }
    }

    // until the predicate returns false
    private void pages(String start, boolean foldersOnly, Predicate<S3Listing> each) throws IOException {
        String token = "";
        int listed = 0;
        for (int read = 0; read < MAX_PAGES && listed <= MAX_LISTED; read++) {
            S3Listing page = page(start, foldersOnly, token);
            listed += page.objects().size() + page.folders().size();
            if (!each.test(page) || page.next().isEmpty()) {
                return;
            }
            token = page.next();
        }
        throw new IOException("S3 returned an endless list");
    }

    private S3Listing page(String start, boolean foldersOnly, String token) throws IOException {
        HttpResponse<byte[]> response = client.list(start, foldersOnly, token);
        if (response.statusCode() != OK) {
            throw S3Error.of(response).exception();
        }
        return S3Listing.read(response.body(), prefix);
    }

    // a server without parts has sent all of it
    private static long size(HttpResponse<byte[]> start) throws IOException {
        String range = start.headers().firstValue("content-range").orElse("/" + start.body().length);
        try {
            return Long.parseLong(range.substring(range.lastIndexOf('/') + 1));
        } catch (NumberFormatException damaged) {
            throw new IOException("S3 did not return the size of a file", damaged);
        }
    }

    private byte[] readPart(String key, long from, int count) throws IOException {
        HttpResponse<byte[]> response = client.part(key, from, count);
        if (response.statusCode() != PART) {
            throw S3Error.of(response).exception();
        }
        return response.body();
    }

    // false where the file is not there, which a bucket that is not there is no case of
    private static boolean found(HttpResponse<byte[]> response) throws IOException {
        if (response.statusCode() / 100 == 2) {
            return true;
        }
        S3Error error = S3Error.of(response);
        if (response.statusCode() == NOT_FOUND && !error.code().equals(NO_BUCKET)) {
            return false;
        }
        throw error.exception();
    }
}
