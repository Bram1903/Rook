/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.running;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.recording.event.EventFields;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.request.PluginRequest;
import ac.rook.core.request.RecordedRequest;
import ac.rook.core.request.Requester;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Duration;

@Getter
public final class RequestedMitigation extends PluginRequest {

    public static final EventType<RequestedMitigation> START = type(
            "plugin-mitigate",
            Field.text("type", requested -> requested.type().name()),
            Field.decimal("strength", RequestedMitigation::strength));
    public static final EventType<RequestedMitigation> END =
            EventType.of("plugin-mitigate-end", Field.number("id", RequestedMitigation::id));

    private final MitigationType type;
    private final double strength;

    public RequestedMitigation(
            Requester requester, String reason, @Nullable Duration duration, MitigationType type, double strength) {
        super(requester, reason, duration);
        this.type = type;
        this.strength = strength;
    }

    public static RequestedMitigation read(EventFields fields) {
        RecordedRequest recorded = RecordedRequest.read(fields);
        MitigationType type = MitigationType.valueOf(fields.text("type"));
        return new RequestedMitigation(
                recorded::plugin, recorded.reason(), recorded.duration(), type, fields.decimal("strength"));
    }
}
