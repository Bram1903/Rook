/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.team;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OptionalNamedConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.List;
import java.util.Optional;

final class TeamRuleCodecs {
    private static final List<NameTagVisibility> VISIBILITIES = List.of(
            NameTagVisibility.ALWAYS,
            NameTagVisibility.NEVER,
            NameTagVisibility.HIDE_FOR_OTHER_TEAMS,
            NameTagVisibility.HIDE_FOR_OWN_TEAM);
    private static final List<String> VISIBILITY_NAMES =
            List.of("always", "never", "hideForOtherTeams", "hideForOwnTeam");
    private static final List<CollisionRule> COLLISION_RULES = List.of(
            CollisionRule.ALWAYS, CollisionRule.NEVER, CollisionRule.PUSH_OTHER_TEAMS, CollisionRule.PUSH_OWN_TEAM);
    private static final List<String> COLLISION_RULE_NAMES =
            List.of("always", "never", "pushOtherTeams", "pushOwnTeam");

    // vanilla's client keeps the rule it had for a name it does not know, which a packet alone cannot tell
    Codec<Optional<NameTagVisibility>> visibilityByName(int maxLength) {
        return new OptionalNamedConstantCodec<>(
                maxLength, VISIBILITIES, visibility -> VISIBILITY_NAMES.get(VISIBILITIES.indexOf(visibility)));
    }

    Codec<Optional<CollisionRule>> collisionRuleByName(int maxLength) {
        return new OptionalNamedConstantCodec<>(
                maxLength, COLLISION_RULES, rule -> COLLISION_RULE_NAMES.get(COLLISION_RULES.indexOf(rule)));
    }

    Codec<NameTagVisibility> visibilityById() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, VISIBILITIES);
    }

    Codec<CollisionRule> collisionRuleById() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, COLLISION_RULES);
    }
}
