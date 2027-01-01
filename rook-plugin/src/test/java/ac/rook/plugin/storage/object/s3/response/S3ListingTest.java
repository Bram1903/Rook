/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.response;

import ac.rook.plugin.storage.object.ObjectInfo;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

class S3ListingTest {

    @Test
    void leavesOutThePrefixAndSaysWhereTheNextPageStarts() throws IOException {
        S3Listing page = read("""
                <Contents><Key>rook/a</Key><Size>5</Size><LastModified>2026-12-19T10:00:00Z</LastModified></Contents>
                <CommonPrefixes><Prefix>rook/names/steve/</Prefix></CommonPrefixes>
                <IsTruncated>true</IsTruncated><NextContinuationToken>b</NextContinuationToken>
                """);

        assertThat(page.objects()).containsExactly(new ObjectInfo("a", 5, Instant.parse("2026-12-19T10:00:00Z")));
        assertThat(page.folders()).containsExactly("steve");
        assertThat(page.next()).isEqualTo("b");
        assertThat(read("<IsTruncated>false</IsTruncated>").next()).isEmpty();
    }

    // or what is missing would look deleted
    @Test
    void neverTakesAPartOfAListForTheWholeOne() {
        assertThatIOException().isThrownBy(() -> read("<IsTruncated>true</IsTruncated>"));
    }

    @Test
    void aFileOutsideThePrefixIsNoListOfOurs() {
        assertThatIOException().isThrownBy(() -> read("<CommonPrefixes><Prefix>r</Prefix></CommonPrefixes>"));
    }

    private static S3Listing read(String content) throws IOException {
        String response = "<ListBucketResult>" + content + "</ListBucketResult>";
        return S3Listing.read(response.getBytes(StandardCharsets.UTF_8), "rook/");
    }
}
