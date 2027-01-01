/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.placeholder;

import ac.rook.api.RookRegistration;
import ac.rook.api.check.RookCheck;
import ac.rook.api.placeholder.RookPlaceholder;
import ac.rook.api.placeholder.RookPlaceholders;
import ac.rook.api.user.RookUser;
import ac.rook.core.RookLogger;
import ac.rook.plugin.api.check.PaperRookChecks;
import ac.rook.plugin.api.registration.Registrations;
import ac.rook.plugin.text.PlainText;
import ac.rook.plugin.text.server.ServerName;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class PaperRookPlaceholders implements RookPlaceholders {

    private static final String SERVER_NAME = "server_name";
    private static final List<String> BUILT_IN =
            List.of("player", "uuid", "client", "version", "brand", "latency", "flags", SERVER_NAME);
    private static final String VIOLATIONS_PREFIX = "violations_";
    private static final Pattern VALID_NAME = Pattern.compile("[a-z0-9_]+");

    private final Registrations registrations;
    private final PaperRookChecks checks;
    private final ServerName serverName;
    private final Map<String, Registered> registered = new ConcurrentHashMap<>();

    public PaperRookPlaceholders(Registrations registrations, PaperRookChecks checks, ServerName serverName) {
        this.registrations = registrations;
        this.checks = checks;
        this.serverName = serverName;
    }

    @Override
    public Optional<String> value(RookUser user, String name) {
        return switch (name) {
            case "player" -> Optional.of(PlainText.of(user.name()));
            case "uuid" -> Optional.of(user.uuid().toString());
            case "client", "version" -> Optional.of(user.clientVersion().name());
            case "brand" -> Optional.of(user.brand().map(PlainText::of).orElse(""));
            case "latency" ->
                Optional.of(user.latency()
                        .map(latency -> Long.toString(latency.toMillis()))
                        .orElse(""));
            case "flags" -> Optional.of(Integer.toString(user.flagCount()));
            case SERVER_NAME -> Optional.of(serverName.get());
            default ->
                name.startsWith(VIOLATIONS_PREFIX)
                        ? violations(user, name.substring(VIOLATIONS_PREFIX.length()))
                        : registered(user, name);
        };
    }

    // empty text for a placeholder that needs the player
    public Optional<String> valueWithoutPlayer(String name) {
        if (name.equals(SERVER_NAME)) {
            return Optional.of(serverName.get());
        }
        return names().contains(name) ? Optional.of("") : Optional.empty();
    }

    @Override
    public RookRegistration register(Plugin plugin, String name, RookPlaceholder placeholder) {
        if (!VALID_NAME.matcher(name).matches() || BUILT_IN.contains(name) || name.startsWith(VIOLATIONS_PREFIX)) {
            throw new IllegalArgumentException("Invalid placeholder name: " + name);
        }
        Registered entry = new Registered(plugin, placeholder);
        return registrations.register(plugin, () -> add(name, entry), () -> registered.remove(name, entry));
    }

    @Override
    public List<String> names() {
        List<String> names = new ArrayList<>(BUILT_IN);
        for (RookCheck check : checks.all()) {
            names.add(VIOLATIONS_PREFIX + check.id());
        }
        registered.keySet().stream().sorted().forEach(names::add);
        return List.copyOf(names);
    }

    private void add(String name, Registered entry) {
        Registered existing = registered.putIfAbsent(name, entry);
        if (existing != null) {
            throw new IllegalStateException("%rk_" + name + "% is already registered by "
                    + existing.plugin().getName());
        }
    }

    private Optional<String> violations(RookUser user, String id) {
        return checks.byId(id).map(check -> Integer.toString(user.violations(check)));
    }

    private Optional<String> registered(RookUser user, String name) {
        Registered placeholder = registered.get(name);
        if (placeholder == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(placeholder.placeholder().value(user));
        } catch (Exception | LinkageError failure) {
            RookLogger.LOG.warn(
                    "Failed to resolve %rk_{}% for {}",
                    name, placeholder.plugin().getName(), failure);
            return Optional.empty();
        }
    }

    private record Registered(Plugin plugin, RookPlaceholder placeholder) {}
}
