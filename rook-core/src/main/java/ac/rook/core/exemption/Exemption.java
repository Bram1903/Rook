/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.exemption;

import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.request.PluginRequest;
import ac.rook.core.request.RecordedRequest;
import ac.rook.core.request.Requester;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
public final class Exemption extends PluginRequest {

    public static final EventType<Exemption> START = type(
            "exempt", Field.text("scope", exemption -> exemption.scope().text()), Field.text("from", Exemption::kinds));
    public static final EventType<Exemption> END = EventType.of("exempt-end", Field.number("id", Exemption::id));

    private static final String SEPARATOR = "+";

    private final ExemptionScope scope;
    private final Set<Exempt> from;

    public Exemption(
            Requester requester, String reason, @Nullable Duration duration, ExemptionScope scope, Set<Exempt> from) {
        super(requester, reason, duration);
        this.scope = scope;
        this.from = Collections.unmodifiableSet(EnumSet.copyOf(from));
    }

    public static Exemption read(EventFields fields) {
        Set<Exempt> from = EnumSet.noneOf(Exempt.class);
        for (String kind : fields.text("from").split("\\" + SEPARATOR)) {
            from.add(Exempt.valueOf(kind));
        }
        RecordedRequest recorded = RecordedRequest.read(fields);
        ExemptionScope scope = ExemptionScope.read(fields.text("scope"));
        return new Exemption(recorded::plugin, recorded.reason(), recorded.duration(), scope, from);
    }

    public boolean covers(CheckInfo check, Exempt kind) {
        return from.contains(kind) && scope.covers(check);
    }

    public boolean covers(Limit limit) {
        return from.contains(Exempt.CHECK) && scope.covers(limit);
    }

    private String kinds() {
        return from.stream().map(Exempt::name).collect(Collectors.joining(SEPARATOR));
    }
}
