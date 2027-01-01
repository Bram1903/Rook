/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.team;

import ac.rook.protocol.chat.ChatFormatting;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.packet.play.clientbound.hud.scoreboard.SetPlayerTeam.Parameters;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public final class TeamParametersCodecByProtocol implements CodecByProtocol<Parameters> {
    private static final int ALLOW_FRIENDLY_FIRE = 1;
    private static final int SEE_FRIENDLY_INVISIBLES = 2;
    private static final int MAX_RULE_CHARACTERS = 40;
    private static final ParametersPart<Integer> OPTIONS = new ParametersPart<>(
            BoxedCodec.ofInt(new ByteCodec()),
            parameters -> (parameters.allowFriendlyFire() ? ALLOW_FRIENDLY_FIRE : 0)
                    | (parameters.seeFriendlyInvisibles() ? SEE_FRIENDLY_INVISIBLES : 0),
            (parameters, options) -> parameters
                    .withAllowFriendlyFire((options & ALLOW_FRIENDLY_FIRE) != 0)
                    .withSeeFriendlyInvisibles((options & SEE_FRIENDLY_INVISIBLES) != 0));

    private final TextCodecByProtocol text = new TextCodecByProtocol();
    private final TeamRuleCodecs rules = new TeamRuleCodecs();
    private final TeamColorCodecs colors = new TeamColorCodecs();

    @Override
    public Codec<Parameters> on(ProtocolIds protocol) {
        Protocol number = protocol.protocol();
        Codec<Text> component = text.on(protocol);
        ParametersPart<Text> displayName = displayName(component);
        ParametersPart<Text> prefix = prefix(component);
        ParametersPart<Text> suffix = suffix(component);
        if (number.isBefore(Release.V1_21_5)) {
            ParametersPart<?> collisionRule = optionalCollisionRule(rules.collisionRuleByName(MAX_RULE_CHARACTERS));
            return new TeamParametersCodec(
                    List.of(
                            displayName,
                            OPTIONS,
                            optionalVisibility(rules.visibilityByName(MAX_RULE_CHARACTERS)),
                            collisionRule,
                            color(colors.byFormattingId()),
                            prefix,
                            suffix),
                    collisionRule);
        }
        ParametersPart<?> visibility = visibility(rules.visibilityById());
        ParametersPart<?> collisionRule = collisionRule(rules.collisionRuleById());
        if (number.isBefore(Release.V26_2)) {
            return new TeamParametersCodec(
                    List.of(
                            displayName,
                            OPTIONS,
                            visibility,
                            collisionRule,
                            color(colors.byFormattingId()),
                            prefix,
                            suffix),
                    collisionRule);
        }
        return new TeamParametersCodec(
                List.of(displayName, prefix, suffix, visibility, collisionRule, color(colors.optionalColor()), OPTIONS),
                collisionRule);
    }

    private static ParametersPart<Text> displayName(Codec<Text> codec) {
        return new ParametersPart<>(codec, Parameters::displayName, Parameters::withDisplayName);
    }

    private static ParametersPart<Text> prefix(Codec<Text> codec) {
        return new ParametersPart<>(codec, Parameters::prefix, Parameters::withPrefix);
    }

    private static ParametersPart<Text> suffix(Codec<Text> codec) {
        return new ParametersPart<>(codec, Parameters::suffix, Parameters::withSuffix);
    }

    private static ParametersPart<?> visibility(Codec<NameTagVisibility> codec) {
        return new ParametersPart<>(
                codec, parameters -> required(parameters.nameTagVisibility()), Parameters::withNameTagVisibility);
    }

    private static ParametersPart<?> optionalVisibility(Codec<Optional<NameTagVisibility>> codec) {
        return new ParametersPart<>(
                codec,
                parameters -> Optional.ofNullable(parameters.nameTagVisibility()),
                (parameters, visibility) -> parameters.withNameTagVisibility(visibility.orElse(null)));
    }

    private static ParametersPart<?> collisionRule(Codec<CollisionRule> codec) {
        return new ParametersPart<>(
                codec, parameters -> required(parameters.collisionRule()), Parameters::withCollisionRule);
    }

    private static <T> T required(@Nullable T rule) {
        if (rule == null) {
            throw new IllegalArgumentException(
                    "Cannot encode a team without a name tag visibility and collision rule from 1.21.5");
        }
        return rule;
    }

    private static ParametersPart<?> optionalCollisionRule(Codec<Optional<CollisionRule>> codec) {
        return new ParametersPart<>(
                codec,
                parameters -> Optional.ofNullable(parameters.collisionRule()),
                (parameters, rule) -> parameters.withCollisionRule(rule.orElse(null)));
    }

    private static ParametersPart<?> color(Codec<ChatFormatting> codec) {
        return new ParametersPart<>(codec, Parameters::color, Parameters::withColor);
    }
}
