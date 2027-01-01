/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.row;

import java.util.concurrent.ArrayBlockingQueue;

public final class BlockPool {

    public static final int FULL_BYTES = 1 << 17;
    static final int SMALL_BYTES = 1 << 12; // a connection that sends little fills no more before its block is written

    private static final int MAX_FREE = 64;

    private final ArrayBlockingQueue<byte[]> full = new ArrayBlockingQueue<>(MAX_FREE);
    private final ArrayBlockingQueue<byte[]> small = new ArrayBlockingQueue<>(MAX_FREE);

    byte[] small() {
        byte[] reused = small.poll();
        return reused != null ? reused : new byte[SMALL_BYTES];
    }

    byte[] full() {
        byte[] reused = full.poll();
        return reused != null ? reused : new byte[FULL_BYTES];
    }

    public void release(byte[] array) {
        if (array.length == FULL_BYTES) {
            full.offer(array);
        } else if (array.length == SMALL_BYTES) {
            small.offer(array);
        }
    }
}
