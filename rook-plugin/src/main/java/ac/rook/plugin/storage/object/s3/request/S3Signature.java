/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.request;

import ac.rook.plugin.storage.config.S3Config;
import ac.rook.plugin.storage.object.Sha256;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

// https://docs.aws.amazon.com/AmazonS3/latest/API/sig-v4-authenticating-requests.html
record S3Signature(S3Config config, InstantSource clock) {

    private static final String ALGORITHM = "AWS4-HMAC-SHA256";
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
    private static final int DAY_LENGTH = "yyyyMMdd".length();

    // the headers to send, those given too
    Map<String, String> headers(String method, URI uri, Map<String, String> given, String sha256) {
        String time = TIME.format(clock.instant());
        SortedMap<String, String> signed = new TreeMap<>(given);
        signed.put("host", host(uri));
        signed.put("x-amz-content-sha256", sha256);
        signed.put("x-amz-date", time);
        String request = request(method, uri, uri.getRawQuery(), signed, sha256);
        Map<String, String> headers = new TreeMap<>(signed);
        headers.remove("host"); // the client sends it by itself
        headers.put(
                "authorization",
                "%s Credential=%s/%s, SignedHeaders=%s, Signature=%s"
                        .formatted(ALGORITHM, config.accessKey(), scope(time), names(signed), sign(time, request)));
        return headers;
    }

    private static String request(
            String method, URI uri, String query, SortedMap<String, String> headers, String sha256) {
        String lines = headers.entrySet().stream()
                .map(header -> header.getKey() + ":" + header.getValue().strip() + "\n")
                .collect(Collectors.joining());
        return String.join("\n", method, uri.getRawPath(), query == null ? "" : query, lines, names(headers), sha256);
    }

    private String sign(String time, String request) {
        String text =
                String.join("\n", ALGORITHM, time, scope(time), Sha256.of(request.getBytes(StandardCharsets.UTF_8)));
        byte[] key = ("AWS4" + config.secretKey()).getBytes(StandardCharsets.UTF_8);
        for (String part : scope(time).split("/")) {
            key = hmac(key, part);
        }
        return HexFormat.of().formatHex(hmac(key, text));
    }

    private String scope(String time) {
        return time.substring(0, DAY_LENGTH) + "/" + config.region() + "/s3/aws4_request";
    }

    private static String names(SortedMap<String, String> headers) {
        return String.join(";", headers.keySet());
    }

    // as the client writes it, without the defaultPort port
    private static String host(URI uri) {
        int defaultPort = uri.getScheme().equals("https") ? 443 : 80;
        boolean isDefault = uri.getPort() == -1 || uri.getPort() == defaultPort;
        return isDefault ? uri.getHost() : uri.getHost() + ":" + uri.getPort();
    }

    private static byte[] hmac(byte[] key, String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
