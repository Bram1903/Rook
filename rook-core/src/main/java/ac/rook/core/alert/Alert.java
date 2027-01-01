/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.alert;

import java.util.Map;
import java.util.UUID;

public sealed interface Alert permits CheckAlert, MitigationAlert, ConnectionAlert {

    String server();

    UUID uniqueId();

    String player();

    String client();

    PlayerStats stats();

    String details();

    int count();

    Alert after(Alert before);

    Object combineKey();

    Map<String, String> placeholders();
}
