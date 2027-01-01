/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config;

import ac.rook.core.alert.AlertConfig;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.config.Threshold;
import ac.rook.core.check.impl.packet.connection.KeepAliveLate;
import ac.rook.core.check.impl.packet.hands.slot.SlotAttack;
import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.punishment.PunishmentStep;
import ac.rook.core.check.punishment.PunishmentType;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.message.Messages;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.core.config.mod.ModAction;
import ac.rook.core.config.section.WritingSection;
import ac.rook.core.recording.RecordingConfig;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.simulation.config.SimulationConfig;
import ac.rook.plugin.storage.config.StorageType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RookConfigReaderTest {

    private static final Path AGGRESSIVE = Path.of("../configs/aggressive/checks.yml");
    private static final List<String> NEVER_BANNED_FAMILIES = List.of("menu", "simulation", "sprint", "vehicle");

    private static final CheckRegistry REGISTRY = new CheckRegistry(List.of(
            new RegisteredCheck(KeepAliveLate.INFO, KeepAliveLate::new),
            new RegisteredCheck(CheckInfo.of(CheckCategory.PACKET, "Other", "Another check"), KeepAliveLate::new)));

    private final List<String> problems = new ArrayList<>();

    @TempDir
    Path folder;

    @Test
    void savesEachFileOnceAndReadsTheShippedFilesAsTheDefaults() throws Exception {
        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(folder.resolve("config.yml")).exists();
        assertThat(folder.resolve("checks.yml")).exists();
        assertThat(config)
                .usingRecursiveComparison()
                .ignoringFields("checks", "commands", "mods")
                .isEqualTo(RookConfig.defaults(REGISTRY));
        assertThat(config.commands().get("ban").type()).isEqualTo(PunishmentType.BAN);
        assertThat(config.messages()).isEqualTo(Messages.DEFAULT);
        assertThat(config.alerts()).isEqualTo(AlertConfig.DEFAULT);
        assertThat(config.recordings()).isEqualTo(RecordingConfig.DEFAULT);
        assertThat(problems).isEmpty();
    }

    @Test
    void aMistakeInOneFileLeavesTheStorageAsItIs() throws Exception {
        Files.writeString(folder.resolve("storage.yml"), "type: plugin");
        Files.writeString(folder.resolve("messages.yml"), "a: [");

        LoadedConfig config = new RookConfigReader(folder, REGISTRY, problems::add).readOrDefaults();

        assertThat(config.storage().type()).contains(StorageType.PLUGIN);
        assertThat(config.config().recordings().deleteAfterDays()).isZero();
        assertThat(config.config().violations().punish()).isFalse();
    }

    @Test
    void aCategorysValueReachesACheckThatSetsNoneAndACheckOwnValueWins() throws Exception {
        write("""
                commands:
                  kick: "kick %rk_player%"
                checks:
                  packet:
                    alert: { at: 3, every: 2 }
                    punish: { at: 10, run: kick }
                  keep-alive:
                    enabled: false
                    alert: { at: 5 }
                """);

        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(config.check(0))
                .isEqualTo(new CheckConfig(
                        false,
                        true,
                        true,
                        3,
                        new Threshold(5, 2),
                        true,
                        List.of(new PunishmentStep(new Threshold(10, 0), "kick")),
                        true));
        assertThat(config.check(1))
                .isEqualTo(new CheckConfig(
                        true,
                        true,
                        true,
                        3,
                        new Threshold(3, 2),
                        true,
                        List.of(new PunishmentStep(new Threshold(10, 0), "kick")),
                        true));
        assertThat(config.commands())
                .containsEntry("kick", new PunishmentCommand(PunishmentType.KICK, "kick %rk_player%"));
        assertThat(problems).isEmpty();
    }

    @Test
    void reportsAWrongValueOnceByItsKeyAndAnUnknownCommandPunishesNobody() throws Exception {
        write("""
                commands:
                  kick: "kick %rk_player%"
                checks:
                  packet:
                    punish: { every: "often", run: kick }
                  other:
                    mitigate: "yes"
                    punish: { at: 4, run: tempban }
                """);

        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(config.check(1))
                .isEqualTo(new CheckConfig(
                        true,
                        true,
                        true,
                        3,
                        new Threshold(1, 1),
                        true,
                        List.of(new PunishmentStep(new Threshold(4, 0), "")),
                        true));
        assertThat(problems)
                .containsExactly(
                        "Failed to read checks.packet.punish.every in checks.yml: expected a whole number of 0 or more",
                        "Failed to read checks.other.mitigate in checks.yml: expected true or false",
                        "Failed to read checks.other.punish.run in checks.yml: unknown command tempban");
    }

    @Test
    void readsTheRecordingsBlockAndReportsAReasonItDoesNotKnow() throws Exception {
        Files.writeString(folder.resolve("config.yml"), """
                recordings:
                  everyone: false
                  save: [flagged, sometimes, noted, flagged]
                  delete-after-days: 3
                  max-size-mb: 512
                """);

        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(config.recordings())
                .isEqualTo(new RecordingConfig(
                        false, true, List.of(SaveReason.FLAGGED, SaveReason.NOTED), 3, 512, 8192, 8));
        assertThat(problems).containsExactly("Failed to read recordings.save in config.yml: unknown reason sometimes");
    }

    @Test
    void aCheckTakesItsPresetAndTheValuesBesideIt() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                commands:
                  ban: "[ban] ban %rk_player%"
                presets:
                  strict: { alert: { at: 2, every: 5 }, punish: { at: 3, run: ban } }
                  watch: { alert: { at: 7, every: 9 }, punish: { at: 0 } }
                checks:
                  inventory: strict
                  inventory.move: watch
                  slot.break: { preset: strict, punish: { at: 8 } }
                  slot: strict
                  slot.limit: watch
                  timer: { mitigate: false }
                  timer.fast: strict
                  attack.reach: off
                  attack.raycast: { alert: { at: 4 }, punish: { at: 6, run: ban } }
                """);

        assertThat(problems).isEmpty();
        assertThat(punishment(config, standard, "slot.attack")).containsExactly("ban at 3");
        assertThat(punishment(config, standard, "slot.break")).containsExactly("ban at 8");
        assertThat(punishment(config, standard, "slot.limit")).isEmpty();
        assertThat(punishment(config, standard, "inventory.use")).containsExactly("ban at 3");
        assertThat(punishment(config, standard, "inventory.move")).isEmpty();
        assertThat(punishment(config, standard, "attack.raycast")).containsExactly("ban at 6");
        assertThat(check(config, standard, "inventory.move").alert()).isEqualTo(new Threshold(7, 9));
        assertThat(check(config, standard, "slot.attack").punishApart()).isFalse();
        assertThat(check(config, standard, "slot.break").punishApart()).isTrue();
        assertThat(check(config, standard, "timer.fast").mitigate()).isFalse();
        assertThat(check(config, standard, "attack.reach").enabled()).isFalse();
        assertThat(check(config, standard, "attack.raycast").enabled()).isTrue();
    }

    @Test
    void aCategoryThatIsOffIsOffForEachCheckWithAPreset() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                presets:
                  watch: { alert: { at: 7, every: 9 } }
                checks:
                  combat: off
                  attack.reach: watch
                """);

        assertThat(problems).isEmpty();
        assertThat(check(config, standard, "attack.reach").enabled()).isFalse();
    }

    @Test
    void aWholeCategoryTakesAPresetOrValuesAndACheckInItItsOwn() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                commands:
                  ban: "[ban] ban %rk_player%"
                presets:
                  ban-fast: { punish: { at: 3, run: ban } }
                  ban-late: { alert: { at: 4, every: 10 }, punish: { at: 30, run: ban } }
                checks:
                  block: { alert: { at: 4, every: 10 }, punish: { at: 30, run: ban } }
                  break.limit: ban-fast
                  combat: ban-late
                  attack.reach: { mitigate: false }
                """);

        assertThat(problems).isEmpty();
        for (String name : List.of("break.raycast", "place.reach", "attack.stab", "attack.reach")) {
            assertThat(punishment(config, standard, name)).containsExactly("ban at 30");
            assertThat(check(config, standard, name).alert()).isEqualTo(new Threshold(4, 10));
        }
        assertThat(punishment(config, standard, "break.limit")).containsExactly("ban at 3");
        assertThat(check(config, standard, "break.raycast").punishApart()).isTrue();
        assertThat(check(config, standard, "attack.stab").punishApart()).isTrue();
        assertThat(check(config, standard, "attack.reach").mitigate()).isFalse();
        assertThat(punishment(config, standard, "swing.attack")).containsExactly("ban at 5");
    }

    @Test
    void aPresetThatDoesNotExistIsReported() throws Exception {
        checks(CheckRegistry.standard(), """
                presets:
                  watch: { alert: { at: 7, every: 9 } }
                checks:
                  attack.reach: wathc
                """);

        assertThat(problems)
                .containsExactly("Failed to read checks.attack.reach.preset in checks.yml: unknown preset wathc");
    }

    @Test
    void everyCheckBansExceptTheseInANewFile() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config =
                new RookConfigReader(folder, standard, problems::add).read().config();

        assertThat(standard.infos().stream()
                        .map(CheckInfo::configName)
                        .filter(check -> !NEVER_BANNED_FAMILIES.contains(check.split("\\.")[0]))
                        .filter(check -> punishment(config, standard, check).isEmpty()))
                .containsExactlyInAnyOrder(
                        "action.hand",
                        "action.use",
                        "backtrack",
                        "break.attack",
                        "break.raycast",
                        "break.use",
                        "fake-lag",
                        "flying.repeat",
                        "groundspoof",
                        "mod",
                        "move.reminder",
                        "move.small",
                        "place.point",
                        "place.raycast",
                        "pong.tick",
                        "post.swing",
                        "post.use",
                        "rotation.boat",
                        "rotation.repeat",
                        "settings.chat",
                        "swing.alone",
                        "swing.click",
                        "swing.use",
                        "target.missing",
                        "target.mixed",
                        "target.position");
    }

    @Test
    void aNewFileSetsNothingAndEachCheckHasItsDefault() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig defaults = RookConfig.defaults(standard);

        RookConfig config =
                new RookConfigReader(folder, standard, problems::add).read().config();

        assertThat(problems).isEmpty();
        assertThat(config.checks()).isEqualTo(defaults.checks());
        assertThat(config.commands()).isEqualTo(defaults.commands());
        assertThat(punishment(config, standard, "slot.attack")).containsExactly("ban at 5");
        assertThat(punishment(config, standard, "attack.raycast")).containsExactly("ban at 50");
        assertThat(punishment(config, standard, "click.slot")).containsExactly("ban at 10");
        assertThat(punishment(config, standard, "timer.slow")).containsExactly("ban at 20");
        assertThat(punishment(config, standard, "inventory.rotate")).containsExactly("ban at 15");
        assertThat(punishment(config, standard, "simulation.speed")).isEmpty();
        assertThat(check(config, standard, "slot.attack").punishApart()).isFalse();
        assertThat(check(config, standard, "attack.raycast").punishApart()).isTrue();
        assertThat(check(config, standard, "mod").alert()).isEqualTo(new Threshold(1, 1));
    }

    @Test
    void theExamplesInANewFileWorkOnceTheyAreNoComment() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        new RookConfigReader(folder, standard, problems::add).read();
        write(Files.readString(folder.resolve("checks.yml")).replace("\n#  ", "\n  "));

        RookConfig config =
                new RookConfigReader(folder, standard, problems::add).read().config();

        assertThat(problems).isEmpty();
        assertThat(check(config, standard, "timer.slow").enabled()).isFalse();
        assertThat(punishment(config, standard, "attack.reach")).containsExactly("ban at 20");
        assertThat(punishment(config, standard, "slot.limit")).containsExactly("ban at 8");
        assertThat(punishment(config, standard, "break.limit")).containsExactly("ban at 30");
        assertThat(check(config, standard, "place.raycast").lastingMitigationsAt())
                .isEqualTo(10);
        assertThat(punishment(config, standard, "attack.raycast")).containsExactly("ban at 50");
    }

    @Test
    void theAggressiveConfigNeverBansLaterThanTheDefaults() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig defaults = RookConfig.defaults(standard);
        Files.copy(AGGRESSIVE, folder.resolve("checks.yml"));

        RookConfig config =
                new RookConfigReader(folder, standard, problems::add).read().config();

        assertThat(problems).isEmpty();
        assertThat(standard.infos())
                .allSatisfy(check -> assertThat(banLevel(config, standard, check))
                        .as(check.configName())
                        .isLessThanOrEqualTo(banLevel(defaults, standard, check)));
        assertThat(banLevel(
                        config,
                        standard,
                        standard.infos()
                                .get(standard.names().find("attack.reach").orElseThrow())))
                .isLessThan(50);
    }

    @Test
    void theLastingLevelOfTheFileWinsOverTheDefault() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                checks:
                  place: { lasting-mitigations-at: 7 }
                  place.raycast: { lasting-mitigations-at: 0 }
                  slot.limit: { lasting-mitigations-at: 4 }
                """);

        assertThat(problems).isEmpty();
        assertThat(check(config, standard, "place.point").lastingMitigationsAt())
                .isEqualTo(7);
        assertThat(check(config, standard, "place.raycast").lastingMitigations())
                .isFalse();
        assertThat(check(config, standard, "slot.limit").lastingMitigationsAt()).isEqualTo(4);
        assertThat(check(config, standard, "slot.attack").lastingMitigationsAt())
                .isEqualTo(3);
        assertThat(check(config, standard, "break.raycast").lastingMitigationsAt())
                .isEqualTo(5);
        assertThat(check(config, standard, "swing.alone").lastingMitigations()).isFalse();
    }

    @Test
    void lastingMitigationsThatAreOffByDefaultStartWithEitherSetting() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                checks:
                  swing.alone: { lasting-mitigations: true }
                  swing.use: { lasting-mitigations-at: 10 }
                  place.raycast: { lasting-mitigations: false, lasting-mitigations-at: 10 }
                """);

        assertThat(problems).isEmpty();
        assertThat(check(config, standard, "swing.alone").lastingMitigations()).isTrue();
        assertThat(check(config, standard, "swing.alone").lastingMitigationsAt())
                .isEqualTo(3);
        assertThat(check(config, standard, "swing.use").lastingMitigations()).isTrue();
        assertThat(check(config, standard, "swing.use").lastingMitigationsAt()).isEqualTo(10);
        assertThat(check(config, standard, "swing.click").lastingMitigations()).isFalse();
        assertThat(check(config, standard, "place.raycast").lastingMitigations())
                .isFalse();
    }

    @Test
    void aCheckThatNeverBansByDefaultBansAtALevelOfTheFile() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                checks:
                  backtrack: { punish: { at: 20 } }
                  fake-lag: { punish: { at: 30, run: ban } }
                  mod: { punish: { at: 1, run: tempban } }
                """);

        assertThat(punishment(config, standard, "backtrack")).containsExactly("ban at 20");
        assertThat(check(config, standard, "backtrack").enabled()).isTrue();
        assertThat(punishment(config, standard, "fake-lag")).containsExactly("ban at 30");
        assertThat(check(config, standard, "mod").punish())
                .noneMatch(step -> step.run().equals("ban"));
        assertThat(problems)
                .containsExactly("Failed to read checks.mod.punish.run in checks.yml: unknown command tempban");
    }

    @Test
    void aCommandThatDoesNotExistNeverBecomesABan() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                checks:
                  attack.reach: { punish: { at: 3, run: kcik } }
                  combat: { punish: { at: 4, run: kcik } }
                  attack.stab: { punish: { at: 6 } }
                """);

        for (String name : List.of("attack.reach", "attack.raycast", "attack.stab")) {
            assertThat(check(config, standard, name).punishes()).isFalse();
        }
        assertThat(problems).hasSize(2).allMatch(problem -> problem.endsWith("unknown command kcik"));
    }

    @Test
    void aFamilyChangesTheLevelOfItsTypesAndNotWhichCountTogether() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                checks:
                  break: { punish: { at: 10 } }
                  slot: { punish: { at: 6 } }
                  attack: { punish: { at: 9, apart: false } }
                """);

        assertThat(problems).isEmpty();
        assertThat(punishment(config, standard, "break.limit")).containsExactly("ban at 10");
        assertThat(check(config, standard, "break.limit").punishApart()).isTrue();
        assertThat(check(config, standard, "slot.limit").punishApart()).isTrue();
        assertThat(check(config, standard, "slot.attack").punishApart()).isFalse();
        assertThat(check(config, standard, "attack.reach").punishApart()).isFalse();
    }

    @Test
    void aPresetOnlyChangesWhatItSets() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                presets:
                  later: { punish: { at: 12 } }
                  quiet: { alert: { at: 40, every: 50 } }
                checks:
                  break.limit: later
                  timer.slow: quiet
                """);

        assertThat(problems).isEmpty();
        assertThat(punishment(config, standard, "break.limit")).containsExactly("ban at 12");
        assertThat(check(config, standard, "break.limit").alert()).isEqualTo(new Threshold(1, 5));
        assertThat(punishment(config, standard, "timer.slow")).containsExactly("ban at 20");
        assertThat(check(config, standard, "timer.slow").alert()).isEqualTo(new Threshold(40, 50));
    }

    @Test
    void aFileCannotNameOrChangeABuiltInPreset() throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        RookConfig config = checks(standard, """
                presets:
                  ban-fast: { punish: { at: 40 } }
                checks:
                  attack.reach: ban-slow
                """);

        assertThat(problems)
                .containsExactly("Failed to read checks.attack.reach.preset in checks.yml: unknown preset ban-slow");
        assertThat(punishment(config, standard, "break.limit")).containsExactly("ban at 10");
        assertThat(punishment(config, standard, "attack.reach")).containsExactly("ban at 50");
    }

    private RookConfig checks(CheckRegistry registry, String text) throws IOException {
        Files.writeString(folder.resolve("checks.yml"), "version: 1\n" + text);
        return new RookConfigReader(folder, registry, problems::add).read().config();
    }

    private static int banLevel(RookConfig config, CheckRegistry registry, CheckInfo check) {
        return check(config, registry, check.configName()).punish().stream()
                .mapToInt(step -> step.threshold().at())
                .filter(level -> level > 0)
                .min()
                .orElse(Integer.MAX_VALUE);
    }

    private static CheckConfig check(RookConfig config, CheckRegistry registry, String name) {
        List<String> names =
                registry.infos().stream().map(CheckInfo::configName).toList();
        return config.check(names.indexOf(name));
    }

    private static List<String> punishment(RookConfig config, CheckRegistry registry, String check) {
        List<String> names =
                registry.infos().stream().map(CheckInfo::configName).toList();
        return config.check(names.indexOf(check)).punish().stream()
                .filter(step -> step.threshold().at() > 0)
                .map(step -> step.run() + " at " + step.threshold().at())
                .toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"""
                  slot: { mitigate: false }
                  slot.attack: { punish: { at: 3, run: ban } }
                """, """
                  slot.attack: { punish: { at: 3, run: ban } }
                  slot: { mitigate: false }
                """, """
                  slot:
                    mitigate: false
                    types:
                      attack: { punish: { at: 3, run: ban } }
                """})
    void aTypeIsSetByItsNameAboveOrBelowItsFamily(String checks) throws Exception {
        CheckRegistry standard = CheckRegistry.standard();
        Files.writeString(
                folder.resolve("checks.yml"), "commands:\n  ban: \"[ban] ban %rk_player%\"\nchecks:\n" + checks);

        RookConfig config =
                new RookConfigReader(folder, standard, problems::add).read().config();

        CheckConfig attack = config.check(standard.infos().indexOf(SlotAttack.INFO));
        assertThat(attack.mitigate()).isFalse();
        assertThat(attack.punish()).containsExactly(new PunishmentStep(new Threshold(3, 0), "ban"));
        assertThat(attack.punishApart()).isTrue();
        assertThat(problems).isEmpty();
    }

    @Test
    void theShippedFilesHoldEveryKeyThatIsRead() throws Exception {
        new RookConfigReader(folder, REGISTRY, problems::add).read().config();
        WritingSection config = new WritingSection();
        WritingSection messages = new WritingSection();
        RookConfig.read(config, new WritingSection(), messages, new WritingSection(), REGISTRY);

        assertThat(keys("config.yml")).containsAll(config.written().keySet());
        assertThat(keys("messages.yml")).containsAll(messages.written().keySet());
    }

    @Test
    void reportsEachKeyItDoesNotRead() throws Exception {
        Files.writeString(folder.resolve("config.yml"), """
                server: lobby
                connection:
                  timeout: 60
                  mitigate: false
                simulation:
                  preset: lenient
                database:
                  enabled: true
                  host: localhost
                recordings: true
                """);
        write("""
                checks:
                  packet:
                    alert: { at: 3, evry: 2 }
                  packets:
                    enabled: false
                """);
        Files.writeString(folder.resolve("messages.yml"), """
                reload:
                  done: "Done"
                """);

        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(problems)
                .containsExactly(
                        "Unknown key server in config.yml",
                        "Unknown key connection.timeout in config.yml",
                        "Unknown key simulation in config.yml",
                        "Unknown key database in config.yml",
                        "Failed to read recordings in config.yml: expected a section",
                        "Unknown key checks.packet.alert.evry in checks.yml, did you mean checks.packet.alert.every?",
                        "Unknown key checks.packets in checks.yml, did you mean checks.packet?",
                        "Unknown key reload in messages.yml");
        assertThat(config.connection().timeoutSeconds()).isEqualTo(30);
        assertThat(config.connection().mitigate()).isFalse();
        assertThat(config.simulation()).isEqualTo(SimulationConfig.DEFAULT);
    }

    @Test
    void reportsAWrongModAndReadsTheOthers() throws Exception {
        Files.writeString(folder.resolve("mods.yml"), """
                version: 1
                mods:
                  Freecam:
                    action: ban
                    channels: ["freecam:"]
                    mod-ids: [FreeCam]
                  Other:
                    action: disconnect
                    channels: ["freecam:", other:main]
                    mod-ids: [freecam, other]
                """);

        RookConfig config =
                new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(config.mods().mods())
                .containsExactly(
                        new ListedMod("Freecam", ModAction.FLAG, List.of("freecam:"), List.of(), List.of("freecam")),
                        new ListedMod(
                                "Other", ModAction.DISCONNECT, List.of("other:main"), List.of(), List.of("other")));
        assertThat(problems).hasSize(2);
        assertThat(problems.toString()).contains("mods.Freecam.action", "freecam: is already listed by Freecam");
    }

    @Test
    void reportsAPlaceholderALineCannotUse() throws Exception {
        Files.writeString(folder.resolve("messages.yml"), """
                alert:
                  flag: "<rk_callsign> <rk_player> <rk_uuid> %rk_check% <rk_limit>"
                  hover:
                    copy: "<rk_player> <rk_level>"
                command:
                  not-online: "<mark><rk_player> <rk_server> %player%"
                """);

        new RookConfigReader(folder, REGISTRY, problems::add).read().config();

        assertThat(problems)
                .containsExactly(
                        "Failed to read alert.flag in messages.yml: %rk_check% is now <rk_check>, no placeholder <rk_limit>",
                        "Failed to read alert.hover.copy in messages.yml: no placeholder <rk_level>",
                        "Failed to read command.not-online in messages.yml: no placeholder <rk_server>");
    }

    private Set<String> keys(String file) {
        return YamlConfiguration.loadConfiguration(folder.resolve(file).toFile())
                .getKeys(true);
    }

    private void write(String checks) throws Exception {
        Files.writeString(folder.resolve("checks.yml"), checks);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mods: {}", "mods: []", "mods:", "mods:\n#  Freecam:\n#    action: disconnect", ""})
    void anEmptyModListIsOff(String mods) throws Exception {
        Files.writeString(folder.resolve("mods.yml"), "version: 1\n" + mods + "\n");

        RookConfigReader reader = new RookConfigReader(folder, REGISTRY, problems::add);
        reader.read();

        assertThat(reader.read().config().mods().mods()).isEmpty();
        assertThat(problems).isEmpty();
    }
}
