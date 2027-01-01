package ac.rook.generator.writer.check;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

record Expect(String release) {

    void equal(String subject, @Nullable Object extracted, @Nullable Object read) {
        if (!Objects.equals(extracted, read)) {
            throw new IllegalStateException(
                    "Expected " + extracted + " for " + subject + " of " + release + " but read " + read);
        }
    }
}
