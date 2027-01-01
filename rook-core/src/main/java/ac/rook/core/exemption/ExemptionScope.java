/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.exemption;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.mitigation.limit.Limit;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public record ExemptionScope(
        @Nullable CheckCategory category,
        @Nullable String check,
        boolean limits,
        @Nullable Limit limit) {

    public static final ExemptionScope EVERY_CHECK = new ExemptionScope(null, null, false, null);
    public static final ExemptionScope EVERY_LIMIT = new ExemptionScope(null, null, true, null);

    private static final String EVERY = "every";
    private static final String CATEGORY = "category.";
    private static final String CHECK = "check.";
    private static final String LIMITS = "limits";
    private static final String LIMIT = "limit.";

    public static ExemptionScope of(CheckCategory category) {
        return new ExemptionScope(category, null, false, null);
    }

    public static ExemptionScope of(String check) {
        return new ExemptionScope(null, check, false, null);
    }

    public static ExemptionScope of(Limit limit) {
        return new ExemptionScope(null, null, true, limit);
    }

    public static ExemptionScope read(String text) {
        if (text.startsWith(CATEGORY)) {
            return of(CheckCategory.valueOf(text.substring(CATEGORY.length()).toUpperCase(Locale.ROOT)));
        }
        if (text.startsWith(CHECK)) {
            return of(text.substring(CHECK.length()));
        }
        if (text.startsWith(LIMIT)) {
            return of(Limit.valueOf(text.substring(LIMIT.length()).toUpperCase(Locale.ROOT)));
        }
        return switch (text) {
            case EVERY -> EVERY_CHECK;
            case LIMITS -> EVERY_LIMIT;
            default -> throw new IllegalArgumentException("Not a scope of an exemption: " + text);
        };
    }

    public boolean covers(CheckInfo info) {
        if (limits) {
            return false;
        }
        if (check != null) {
            return check.equals(info.configName());
        }
        return category == null || category == info.category();
    }

    public boolean covers(Limit reached) {
        return limits && (limit == null || limit == reached);
    }

    public String text() {
        if (limits) {
            return limit != null ? LIMIT + limit.name().toLowerCase(Locale.ROOT) : LIMITS;
        }
        if (check != null) {
            return CHECK + check;
        }
        return category != null ? CATEGORY + category.name().toLowerCase(Locale.ROOT) : EVERY;
    }
}
