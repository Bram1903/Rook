/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config;

import ac.rook.core.alert.AlertConfig;
import ac.rook.core.check.config.CheckConfig;
import ac.rook.core.check.config.CheckConfigReader;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.info.CheckName;
import ac.rook.core.check.punishment.PunishmentCommand;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.violation.ViolationConfig;
import ac.rook.core.config.message.Messages;
import ac.rook.core.config.message.Texts;
import ac.rook.core.config.mod.ModConfig;
import ac.rook.core.config.section.ConfigSection;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.config.section.WritingSection;
import ac.rook.core.player.action.click.ClickConfig;
import ac.rook.core.player.connection.limit.ConnectionConfig;
import ac.rook.core.recording.RecordingConfig;
import ac.rook.core.simulation.config.SimulationConfig;
import lombok.With;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public record RookConfig(
        @With List<CheckConfig> checks,
        @With ViolationConfig violations,
        Map<String, PunishmentCommand> commands,
        AlertConfig alerts,
        RecordingConfig recordings,
        @With ConnectionConfig connection,
        @With ClickConfig clicks,
        HideConfig hide,
        boolean bypassPermissions,
        SimulationConfig simulation,
        ModConfig mods,
        Messages messages) {

    private static final String CHECKS = "checks";
    private static final String PRESETS = "presets";
    private static final String RECORDINGS = "recordings";
    private static final String CONNECTION = "connection";
    private static final String CLICKS = "clicks";
    private static final String HIDE = "hide";
    private static final String MOVEMENT = "movement";
    private static final String MODS = "mods";

    private static final Predicate<String> ANY_COMMAND = _ -> true;

    public RookConfig {
        checks = List.copyOf(checks);
        commands = Collections.unmodifiableMap(new LinkedHashMap<>(commands));
    }

    public static RookConfig defaults(CheckRegistry registry) {
        return of(registry, Map.of());
    }

    public static RookConfig of(CheckRegistry registry, Map<String, String> settings) {
        ConfigSection files = new MemorySection(settings);
        return read(files, files, files, files, registry);
    }

    public static RookConfig read(
            ConfigSection config,
            ConfigSection checks,
            ConfigSection messages,
            ConfigSection mods,
            CheckRegistry registry) {
        Map<String, PunishmentCommand> commands = PunishmentCommand.readAll(checks.section("commands"));
        boolean heuristics = config.section(CHECKS).bool("backtrack-and-fake-lag", true);
        return new RookConfig(
                readChecks(
                        new CheckConfigReader(checks.section(CHECKS), checks.section(PRESETS), commands::containsKey),
                        heuristics,
                        registry),
                ViolationConfig.read(config.section(CHECKS), ViolationConfig.DEFAULT),
                commands,
                AlertConfig.read(config),
                RecordingConfig.read(config.section(RECORDINGS), RecordingConfig.DEFAULT),
                ConnectionConfig.read(config.section(CONNECTION), ConnectionConfig.DEFAULT),
                ClickConfig.read(config.section(CLICKS), ClickConfig.DEFAULT),
                HideConfig.read(config.section(HIDE), HideConfig.DEFAULT),
                config.section(CHECKS).bool("bypass-permissions", false),
                SimulationConfig.read(config.section(MOVEMENT), SimulationConfig.DEFAULT),
                ModConfig.read(mods.section(MODS), ModConfig.NONE),
                Texts.read(Messages.DEFAULT, messages));
    }

    public CheckConfig check(int index) {
        return checks.get(index);
    }

    public RookConfig withCheck(int index, UnaryOperator<CheckConfig> change) {
        List<CheckConfig> changed = new ArrayList<>(checks);
        changed.set(index, change.apply(checks.get(index)));
        return withChecks(changed);
    }

    public RookConfig withSettings(ConfigSection settings, CheckRegistry registry) {
        ConfigSection sections = settings.section(CHECKS);
        List<CheckConfig> read = new ArrayList<>(checks.size());
        for (int index = 0; index < checks.size(); index++) {
            read.add(CheckConfig.read(checkSection(sections, registry.info(index)), check(index), ANY_COMMAND));
        }
        return new RookConfig(
                read,
                ViolationConfig.read(sections, violations),
                commands,
                alerts,
                RecordingConfig.read(settings.section(RECORDINGS), recordings),
                ConnectionConfig.read(settings.section(CONNECTION), connection),
                ClickConfig.read(settings.section(CLICKS), clicks),
                hide,
                bypassPermissions,
                SimulationConfig.read(settings.section(MOVEMENT), simulation),
                ModConfig.read(settings.section(MODS), mods),
                messages);
    }

    public SequencedMap<String, String> settings(CheckRegistry registry) {
        WritingSection written = new WritingSection();
        withSettings(written, registry);
        return written.written();
    }

    private static List<CheckConfig> readChecks(CheckConfigReader reader, boolean heuristics, CheckRegistry registry) {
        List<CheckConfig> read = new ArrayList<>(registry.infos().size());
        for (CheckInfo info : registry.infos()) {
            CheckConfig check = reader.read(info);
            read.add(info.heuristic() && !heuristics ? check.withEnabled(false) : check);
        }
        return read;
    }

    private static ConfigSection checkSection(ConfigSection sections, CheckInfo info) {
        ConfigSection family = sections.section(info.checkName().familyKey());
        String type = info.checkName().typeKey();
        return type == null ? family : typeSection(family, type);
    }

    private static ConfigSection typeSection(ConfigSection family, String type) {
        return family.section(CheckName.TYPES).section(type);
    }
}
