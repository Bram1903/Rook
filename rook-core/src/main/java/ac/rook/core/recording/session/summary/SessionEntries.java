/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.summary;

import ac.rook.core.BuildInfo;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.pipeline.Pipeline;
import ac.rook.protocol.user.pipeline.PipelineHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.stream.Collectors;

public record SessionEntries(ProtocolUser user) {

    public static final String STARTED_BY = "recording.started-by";

    public static final String PROMOTED = "promoted";

    private static final String MANUAL = "manual";
    private static final String LEFT_OUT =
            "light, forwarded address, chat packets, command arguments, dialog answers, cookies, proxy messages";

    public static SequencedMap<String, String> entries(String key, String value) {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        entries.put(key, value);
        return entries;
    }

    public static RecordingRequest promotion(Map<String, String> entries) {
        return new RecordingRequest(label(entries.getOrDefault("label", "")), entries.get(PROMOTED));
    }

    public static @Nullable RecordingRequest request(Map<String, String> header) {
        if (!MANUAL.equals(header.get("recording"))) {
            return null;
        }
        return new RecordingRequest(
                label(header.getOrDefault("recording.label", "")),
                header.getOrDefault(STARTED_BY, ""),
                !"false".equals(header.get(RecordingRequest.MITIGATE)));
    }

    public static SequencedMap<String, String> promoted(RecordingRequest request) {
        SequencedMap<String, String> entries = entries(PROMOTED, request.startedBy());
        entries.put("label", request.label().word());
        return entries;
    }

    public SequencedMap<String, String> header(
            SequencedMap<String, String> server,
            @Nullable RecordingRequest request,
            SequencedMap<String, String> settings) {
        SequencedMap<String, String> header = new LinkedHashMap<>();
        putBuild(header);
        header.putAll(server);
        putPlayer(header);
        putRecording(header, request);
        header.putAll(settings);
        return header;
    }

    public SequencedMap<String, String> pipeline(Pipeline pipeline) {
        SequencedMap<String, String> handlers = entries("inbound", handlers(pipeline.inbound()));
        handlers.put("outbound", handlers(pipeline.outbound()));
        return handlers;
    }

    private static void putBuild(SequencedMap<String, String> header) {
        header.put("rook.version", BuildInfo.VERSION);
        header.put("rook.commit", BuildInfo.COMMIT);
    }

    private void putPlayer(SequencedMap<String, String> header) {
        header.put("player.protocol", Integer.toString(user.protocol().number()));
        header.put("player.releases", releases());
        header.put("player.uuid", user.uniqueId().toString());
        header.put("player.name", user.name());
    }

    private String releases() {
        return user.protocol().releases().stream().map(Release::name).collect(Collectors.joining(", "));
    }

    private static void putRecording(SequencedMap<String, String> header, @Nullable RecordingRequest request) {
        header.put("recording.left-out", LEFT_OUT);
        if (request == null) {
            header.put("recording", "automatic");
            header.put("recording.label", RecordingLabel.UNKNOWN.word());
            return;
        }
        header.put("recording", MANUAL);
        header.put("recording.label", request.label().word());
        header.put(STARTED_BY, request.startedBy());
        header.put(RecordingRequest.MITIGATE, Boolean.toString(request.mitigate()));
    }

    private static RecordingLabel label(String word) {
        RecordingLabel known = RecordingLabel.of(word);
        return known != null ? known : RecordingLabel.UNKNOWN;
    }

    private static String handlers(List<PipelineHandler> handlers) {
        List<String> each = new ArrayList<>(handlers.size());
        for (PipelineHandler handler : handlers) {
            String plugin = handler.plugin() != null ? " " + handler.plugin() : "";
            each.add(handler.name() + " " + handler.className() + plugin);
        }
        return String.join(", ", each);
    }
}
