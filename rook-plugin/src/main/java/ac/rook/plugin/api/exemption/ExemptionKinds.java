/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.exemption;

import ac.rook.api.exemption.RookExemptionType;
import ac.rook.core.exemption.Exempt;

import java.util.EnumSet;
import java.util.Set;

final class ExemptionKinds {

    private ExemptionKinds() {}

    static Set<Exempt> exempt(Set<RookExemptionType> types) {
        Set<Exempt> kinds = EnumSet.noneOf(Exempt.class);
        types.forEach(type -> kinds.add(type == RookExemptionType.ALL ? Exempt.CHECK : Exempt.valueOf(type.name())));
        return kinds;
    }

    static Set<RookExemptionType> types(Set<Exempt> kinds) {
        Set<RookExemptionType> types = EnumSet.noneOf(RookExemptionType.class);
        kinds.forEach(kind ->
                types.add(kind == Exempt.CHECK ? RookExemptionType.ALL : RookExemptionType.valueOf(kind.name())));
        return Set.copyOf(types);
    }
}
