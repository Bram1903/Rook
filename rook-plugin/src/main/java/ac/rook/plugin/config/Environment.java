/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.config;

import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// fills ${NAME} with the environment variable of that name, so that many servers can share one file
public record Environment(Function<String, @Nullable String> variables) {

    public static final Environment OF_PROCESS = new Environment(System::getenv);

    private static final Pattern VARIABLE = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)}");

    // one that is not set is left as it is written
    public String fill(String text, Consumer<String> missing) {
        return VARIABLE.matcher(text).replaceAll(found -> {
            String value = variables.apply(found.group(1));
            if (value == null) {
                missing.accept(found.group(1));
            }
            return Matcher.quoteReplacement(value != null ? value : found.group());
        });
    }
}
