/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.command.info;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.message.command.HelpText;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.plugin.staff.command.CommandCall;
import ac.rook.plugin.staff.command.CommandInfo;
import ac.rook.plugin.staff.command.CommandRegistry;
import ac.rook.plugin.staff.command.PluginCommand;
import ac.rook.plugin.staff.command.RegisteredCommand;
import ac.rook.plugin.staff.command.RookCommand;
import ac.rook.plugin.text.BuildText;
import ac.rook.plugin.text.Placeholders;
import ac.rook.plugin.update.AvailableUpdate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class HelpCommand implements RookCommand {

    public static final CommandInfo INFO = CommandInfo.of("", "List the commands you can use");

    // the description of a word that is no command of its own
    private static final Map<String, String> GROUPS =
            Map.of("record", "Record players and manage recordings", "debug", "Measure CPU usage and add lag");

    private final ConfigHolder config;
    private final CommandRegistry registry;
    private final AvailableUpdate update;

    public HelpCommand(ConfigHolder config, CommandRegistry registry, AvailableUpdate update) {
        this.config = config;
        this.registry = registry;
        this.update = update;
    }

    @Override
    public void run(CommandCall call) {
        HelpText text = config.current().messages().command().help();
        List<Component> lines = new ArrayList<>();
        lines.add(Placeholders.message(text.title(), "version", BuildText.current()));
        update.visibleTo(call.sender()).ifPresent(build -> lines.add(update(text, build)));
        forms(call).forEach((word, forms) -> lines.add(command(text, word, forms)));
        for (PluginCommand command : registry.pluginCommands()) {
            if (registry.allows(command, call.source())) {
                Component usage = usage(text, command.word(), command.description());
                lines.add(line(text, command.word(), command.description(), usage));
            }
        }
        call.reply(Component.join(JoinConfiguration.newlines(), lines));
    }

    // by the first word, since a command such as /rook record has several forms
    private Map<String, List<CommandInfo>> forms(CommandCall call) {
        return registry.commands().stream()
                .map(RegisteredCommand::info)
                .filter(info -> !info.root() && info.allows(call.sender()))
                .collect(
                        Collectors.groupingBy(info -> info.path().getFirst(), LinkedHashMap::new, Collectors.toList()));
    }

    private static Component update(HelpText text, PublishedBuild build) {
        return Placeholders.message(text.update(), "version", build.version().toString())
                .clickEvent(ClickEvent.openUrl(build.page().toString()));
    }

    private static Component command(HelpText text, String word, List<CommandInfo> forms) {
        List<Component> usages = forms.stream()
                .map(form -> usage(text, form.usage(), form.description()))
                .toList();
        String description = GROUPS.getOrDefault(word, forms.getFirst().description());
        return line(text, word, description, Component.join(JoinConfiguration.newlines(), usages));
    }

    private static Component usage(HelpText text, String usage, String description) {
        return Placeholders.message(text.usage(), "command", usage, "description", description);
    }

    private static Component line(HelpText text, String word, String description, Component usages) {
        return Placeholders.message(text.command(), "command", word, "description", description)
                .hoverEvent(usages)
                .clickEvent(ClickEvent.suggestCommand("/rook " + word + " "));
    }
}
