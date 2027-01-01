/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.http;

import java.net.http.HttpHeaders;
import java.time.Duration;

public interface RateLimit {

    boolean exceeded(int status, HttpHeaders headers);

    Duration untilReset(long resetHeader);
}
