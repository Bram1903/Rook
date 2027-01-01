/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.setting;

import ac.rook.api.setting.RookSetting;
import ac.rook.api.setting.event.RookReloadEvent;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.config.LoadedConfig;
import ac.rook.plugin.config.RookConfigReader;
import ac.rook.plugin.config.reload.ConfigReload;
import ac.rook.plugin.webhook.FakeTransport;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReloadEventsTest {

    @Test
    void aReloadIsHeardWithWhatChangedAndKeepsAnOverride(@TempDir Path folder) throws IOException {
        Plugin network = new TestPlugin("Network").plugin();
        RookConfigReader reader = new RookConfigReader(folder, CheckRegistry.standard(), _ -> {});
        LoadedConfig files = reader.read();
        ConfigHolder config = new ConfigHolder(files.config());
        ConfigReload reload = new ConfigReload(reader, config, files.settings());
        PaperRookEvents events = new PaperRookEvents(new Registrations(new TestPlugin("Rook").plugin()));
        PaperRookChecks checks = new PaperRookChecks(CheckRegistry.standard(), config);
        SettingBindings bindings = new SettingBindings(checks);
        reload.listen(new SettingEvents(events, bindings));
        reload.override(read -> bindings.write(read, RookSetting.MAX_FLAGS, 7), network);
        List<RookReloadEvent> heard = new ArrayList<>();
        events.subscribe(network, RookReloadEvent.class, heard::add);
        Path webhooks = folder.resolve("webhooks.yml");
        Files.writeString(
                webhooks, Files.readString(webhooks).replaceFirst("url: \"\"", "url: \"" + FakeTransport.URL + "\""));

        reload.reload(null);
        Path general = folder.resolve("config.yml");
        Files.writeString(general, Files.readString(general).replaceFirst("  punish: false", "  punish: true"));
        reload.reload(network);

        assertThat(heard).hasSize(2);
        assertThat(heard.getFirst().changed()).isEmpty();
        assertThat(heard.getFirst().plugin()).isEmpty();
        RookReloadEvent second = heard.getLast();
        assertThat(second.changed()).containsExactly(RookSetting.PUNISH);
        assertThat(second.before(RookSetting.PUNISH)).isFalse();
        assertThat(second.after(RookSetting.PUNISH)).isTrue();
        assertThat(second.after(RookSetting.MAX_FLAGS)).isEqualTo(7);
        assertThat(second.plugin()).contains(network);
    }
}
