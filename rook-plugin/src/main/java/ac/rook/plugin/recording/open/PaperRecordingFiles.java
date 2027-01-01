/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.open;

import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.RecordingFiles;
import ac.rook.plugin.recording.RecordingThread;
import ac.rook.plugin.recording.event.RecordingEvents;
import ac.rook.plugin.recording.storage.SavedListener;
import ac.rook.plugin.runtime.Folia;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

public final class PaperRecordingFiles implements RecordingFiles {

    private final OpenRecordings open;
    private final RecordingSaver saver;
    private final UnsavedRecordings unsaved;
    private final Supplier<String> serverName;
    private final RecordingThread thread;
    private final RecordingEvents events;
    private final boolean folia = Folia.present();
    private final String runId = UUID.randomUUID().toString(); // the recordings of one run share clock.nano

    public PaperRecordingFiles(
            OpenRecordings open,
            RecordingSaver saver,
            UnsavedRecordings unsaved,
            Supplier<String> serverName,
            RecordingThread thread,
            RecordingEvents events) {
        this.open = open;
        this.saver = saver;
        this.unsaved = unsaved;
        this.serverName = serverName;
        this.thread = thread;
        this.events = events;
    }

    @Override
    @SuppressWarnings("deprecation") // Paper has the protocol number nowhere else
    public Start start(ProtocolUser user) {
        long nanos = PacketClock.nanos();
        Instant now = Instant.now();
        String id = HexFormat.of().toHexDigits(ThreadLocalRandom.current().nextInt());
        SequencedMap<String, String> header = new LinkedHashMap<>();
        header.put("recording.id", id);
        header.put("server.name", serverName.get());
        header.put("server.software", Bukkit.getName());
        header.put("server.version", Bukkit.getVersion());
        header.put("server.minecraft", Bukkit.getMinecraftVersion());
        header.put("server.protocol", Integer.toString(Bukkit.getUnsafe().getProtocolVersion()));
        header.put("server.folia", Boolean.toString(folia));
        header.put("server.run", runId);
        header.put("server.plugins", plugins());
        header.put("clock.wall", now.toString());
        header.put("clock.nano", Long.toString(nanos));
        header.put("clock.step", Long.toString(PacketClock.STEP_NANOS));
        return new Start(open.file(now, user.name(), id), nanos, header);
    }

    @Override
    public Runnable end(ProtocolUser user, ClosedRecording closed) {
        SavedListener saved = events.saved(user);
        Optional<SavedListener> deleted = closed.saved() ? Optional.empty() : events.deleted(user);
        if (deleted.isPresent()) {
            return () -> thread.execute(() -> unsaved.delete(closed, deleted.get()));
        }
        return () -> thread.execute(() -> saver.save(closed, saved));
    }

    @Override
    public Runnable discard(ProtocolUser user, ClosedRecording closed) {
        return () -> thread.execute(() -> saver.save(closed, (_, _) -> {}));
    }

    @Override
    public Optional<PluginSave> pluginSave(ProtocolUser user) {
        return events.pluginSave(user);
    }

    @Override
    public void ended(ProtocolUser user) {
        events.ended(user);
    }

    private static String plugins() {
        List<String> plugins = new ArrayList<>();
        for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            plugins.add(plugin.getPluginMeta().getName() + " "
                    + plugin.getPluginMeta().getVersion());
        }
        return String.join(", ", plugins);
    }
}
