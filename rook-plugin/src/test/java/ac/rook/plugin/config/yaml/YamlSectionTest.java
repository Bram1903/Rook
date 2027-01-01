/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config.yaml;

import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.config.section.ConfigSection;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.recording.RecordingConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class YamlSectionTest {

    private final List<String> problems = new ArrayList<>();

    @TempDir
    Path folder;

    @Test
    void readsTheSameRecordAsTheSameSettingsInMemory() throws IOException {
        ConfigSection yaml = yaml("""
                recordings:
                  everyone: false
                  save: [flagged, noted]
                  delete-after-days: 3
                """);
        ConfigSection memory = new MemorySection(Map.of(
                "recordings.everyone", "false",
                "recordings.save", "flagged, noted",
                "recordings.delete-after-days", "3"));

        assertThat(RecordingConfig.read(yaml.section("recordings"), RecordingConfig.DEFAULT))
                .isEqualTo(RecordingConfig.read(memory.section("recordings"), RecordingConfig.DEFAULT))
                .isNotEqualTo(RecordingConfig.DEFAULT);
        assertThat(problems).isEmpty();
    }

    @Test
    void reportsAValueOfTheWrongTypeOnceByItsWholeKeyAndTakesTheDefaultAsInMemory() throws IOException {
        ConfigSection yaml = yaml("""
                checks:
                  packet:
                    mitigate: "yes"
                    alert: { at: -2 }
                """);
        ConfigSection memory = new MemorySection(Map.of(
                "checks.packet.mitigate", "yes",
                "checks.packet.alert.at", "-2"));

        ConfigSection packet = yaml.section("checks").section("packet");
        CheckConfig fromYaml = CheckConfig.read(packet, CheckConfig.DEFAULT, _ -> true);
        CheckConfig readAgain = CheckConfig.read(packet, CheckConfig.DEFAULT, _ -> true);
        CheckConfig fromMemory =
                CheckConfig.read(memory.section("checks").section("packet"), CheckConfig.DEFAULT, _ -> true);

        assertThat(fromYaml).isEqualTo(readAgain).isEqualTo(fromMemory).isEqualTo(CheckConfig.DEFAULT);
        assertThat(problems)
                .containsExactly(
                        "Failed to read checks.packet.mitigate in config.yml: expected true or false",
                        "Failed to read checks.packet.alert.at in config.yml: expected a whole number of 0 or more");
    }

    @Test
    void givesEveryTextBelowASectionAndReportsTheRest() throws IOException {
        ConfigSection yaml = yaml("""
                commands:
                  kick: "kick %rk_player%"
                  staff:
                    ban: "ban %rk_player%"
                  count: 3
                """);

        assertThat(yaml.section("commands").texts())
                .isEqualTo(Map.of("kick", "kick %rk_player%", "staff.ban", "ban %rk_player%"));
        assertThat(problems).containsExactly("Failed to read commands.count in config.yml: expected text");
    }

    private ConfigSection yaml(String text) throws IOException {
        Files.writeString(folder.resolve("config.yml"), text);
        return new YamlLoader(folder, problems::add)
                .load(new ShippedFile("config.yml", "version: 1\n", Set.of(), Set.of(), Set.of()))
                .root();
    }
}
