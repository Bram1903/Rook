/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.batch;

import ac.rook.core.recording.bytes.ByteWriter;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class BatchIndexTest {

    private static final BatchHeader HEADER = new BatchHeader(0, 5, 10, 0, 100, 20);

    @Test
    void readsBackWhereEachBatchStarts() {
        BatchIndex index = new BatchIndex();
        index.add(100, HEADER);
        index.add(250, HEADER);

        assertThat(BatchIndex.read(index.body().array()))
                .containsExactly(new IndexedBatch(100, HEADER), new IndexedBatch(250, HEADER));
    }

    // a file of a few MB could otherwise take hundreds of them in memory
    @Test
    void takesNoMoreBatchesThanAFileCanHave() {
        ByteWriter body = new ByteWriter();
        body.varLong(1 << 19);
        byte[] index = Arrays.copyOf(body.array(), 4 << 20);

        assertThatIllegalStateException().isThrownBy(() -> BatchIndex.read(index));
    }
}
