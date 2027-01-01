/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.summary;

import ac.rook.core.recording.event.EventType;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SessionCounts {

    private final Map<String, Integer> flags = new LinkedHashMap<>();
    private int mitigations;
    private int punishments;

    public <E> void count(EventType<E> type, E event) {
        switch (type.name()) {
            case "flag" -> flags.merge((String) type.value("check", event), 1, Integer::sum);
            case "mitigate" -> mitigations++;
            case "punished", "external-punishment" -> punishments++;
            // a disconnect for a mod on the list runs no command, so no punished event follows it
            case "punish" -> punishments += (boolean) type.value("disconnect", event) ? 1 : 0;
            default -> {}
        }
    }

    public SessionSummary summary() {
        return new SessionSummary(flags, mitigations, punishments);
    }
}
