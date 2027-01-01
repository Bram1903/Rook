/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.hud.scoreboard;

import ac.rook.protocol.chat.ChatFormatting;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.constant.NullableConstantCodec;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.codec.action.ActionFieldCodec;
import ac.rook.protocol.codec.field.codec.action.ActionPart;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.scores.team.CollisionRule;
import ac.rook.protocol.world.scores.team.NameTagVisibility;
import ac.rook.protocol.world.scores.team.TeamParametersCodec;
import ac.rook.protocol.world.scores.team.TeamParametersCodecByProtocol;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class SetPlayerTeam extends ClientboundPacket {
    private static final ObjectField<String> NAME = new ObjectField<>(0);
    private static final NullableField<Action> ACTION = new NullableField<>(1);
    private static final NullableField<Parameters> PARAMETERS = new NullableField<>(2);
    private static final NullableField<List<String>> PLAYERS = new NullableField<>(3);

    public SetPlayerTeam(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        TeamParametersCodecByProtocol parameters = new TeamParametersCodecByProtocol();
        StringCodec string = new StringCodec();
        codecs.from(Release.V1_21_4, NAME.as(string), action(parameters, string));
    }

    public String name() {
        return values.objectAt(NAME);
    }

    public void name(String name) {
        values.set(NAME, name);
    }

    public @Nullable Action action() {
        return values.nullableAt(ACTION);
    }

    public void action(Action action) {
        values.set(ACTION, action);
    }

    public @Nullable Parameters parameters() {
        return values.nullableAt(PARAMETERS);
    }

    public void parameters(Parameters parameters) {
        values.set(PARAMETERS, parameters);
    }

    // null where the packet sets no rule. Where it was sent, the texts beside it are not decoded
    public @Nullable CollisionRule collisionRule() {
        if (values.sent(PARAMETERS) && values.fieldCodec(PARAMETERS) instanceof ActionFieldCodec<?> codec) {
            int at = codec.numberIndex(PARAMETERS.index(), values.sentBuffer(), values.sentStart(PARAMETERS));
            return at < 0 ? null : parametersCodec(codec).collisionRule(values.sentBuffer(), at);
        }
        Parameters parameters = parameters();
        return parameters == null ? null : parameters.collisionRule();
    }

    private static TeamParametersCodec parametersCodec(ActionFieldCodec<?> codec) {
        if (codec.codecOf(PARAMETERS.index()) instanceof RequiredCodec<?>(TeamParametersCodec parameters)) {
            return parameters;
        }
        throw new IllegalStateException("No parameters in the packet on this release");
    }

    public @Nullable List<String> players() {
        return values.nullableAt(PLAYERS);
    }

    public void players(List<String> players) {
        values.set(PLAYERS, List.copyOf(players));
    }

    // vanilla's client reads nothing after a method it does not know
    private static FieldCodecByProtocol action(TeamParametersCodecByProtocol parameters, Codec<String> player) {
        List<Action> withPlayers = List.of(Action.ADD, Action.JOIN, Action.LEAVE);
        return protocol -> new ActionFieldCodec<>(
                ACTION,
                new NullableConstantCodec<>(
                        new ByteCodec(), List.of(Action.ADD, Action.REMOVE, Action.CHANGE, Action.JOIN, Action.LEAVE)),
                List.of(
                        new ActionPart<>(PARAMETERS, parameters.on(protocol), List.of(Action.ADD, Action.CHANGE)),
                        new ActionPart<>(PLAYERS, new ListCodec<>(player), withPlayers)));
    }

    public enum Action {
        ADD,
        REMOVE,
        CHANGE,
        JOIN,
        LEAVE;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class Parameters {
        private final Text displayName;
        private final Text prefix;
        private final Text suffix;
        private final boolean allowFriendlyFire;
        private final boolean seeFriendlyInvisibles;
        private final @Nullable NameTagVisibility nameTagVisibility;
        private final @Nullable CollisionRule collisionRule;
        private final ChatFormatting color;

        private Parameters(
                Text displayName,
                Text prefix,
                Text suffix,
                boolean allowFriendlyFire,
                boolean seeFriendlyInvisibles,
                @Nullable NameTagVisibility nameTagVisibility,
                @Nullable CollisionRule collisionRule,
                ChatFormatting color) {
            this.displayName = Objects.requireNonNull(displayName);
            this.prefix = Objects.requireNonNull(prefix);
            this.suffix = Objects.requireNonNull(suffix);
            this.allowFriendlyFire = allowFriendlyFire;
            this.seeFriendlyInvisibles = seeFriendlyInvisibles;
            this.nameTagVisibility = nameTagVisibility;
            this.collisionRule = collisionRule;
            this.color = Objects.requireNonNull(color);
        }

        public static Parameters of(Text displayName) {
            Text empty = Text.literal("");
            return new Parameters(
                    displayName,
                    empty,
                    empty,
                    true,
                    true,
                    NameTagVisibility.ALWAYS,
                    CollisionRule.ALWAYS,
                    ChatFormatting.RESET);
        }

        public Text displayName() {
            return displayName;
        }

        public Text prefix() {
            return prefix;
        }

        public Text suffix() {
            return suffix;
        }

        public boolean allowFriendlyFire() {
            return allowFriendlyFire;
        }

        public boolean seeFriendlyInvisibles() {
            return seeFriendlyInvisibles;
        }

        public @Nullable NameTagVisibility nameTagVisibility() {
            return nameTagVisibility;
        }

        public @Nullable CollisionRule collisionRule() {
            return collisionRule;
        }

        public ChatFormatting color() {
            return color;
        }

        public Parameters withDisplayName(Text displayName) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withPrefix(Text prefix) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withSuffix(Text suffix) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withAllowFriendlyFire(boolean allowFriendlyFire) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withSeeFriendlyInvisibles(boolean seeFriendlyInvisibles) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withNameTagVisibility(@Nullable NameTagVisibility nameTagVisibility) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withCollisionRule(@Nullable CollisionRule collisionRule) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        public Parameters withColor(ChatFormatting color) {
            return new Parameters(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        @Override
        public boolean equals(@Nullable Object other) {
            return other instanceof Parameters parameters
                    && parameters.displayName.equals(displayName)
                    && parameters.prefix.equals(prefix)
                    && parameters.suffix.equals(suffix)
                    && parameters.allowFriendlyFire == allowFriendlyFire
                    && parameters.seeFriendlyInvisibles == seeFriendlyInvisibles
                    && parameters.nameTagVisibility == nameTagVisibility
                    && parameters.collisionRule == collisionRule
                    && parameters.color == color;
        }

        @Override
        public int hashCode() {
            return Objects.hash(
                    displayName,
                    prefix,
                    suffix,
                    allowFriendlyFire,
                    seeFriendlyInvisibles,
                    nameTagVisibility,
                    collisionRule,
                    color);
        }

        @Override
        public String toString() {
            return "Parameters[displayName=" + displayName + ", prefix=" + prefix + ", suffix=" + suffix
                    + ", allowFriendlyFire=" + allowFriendlyFire + ", seeFriendlyInvisibles=" + seeFriendlyInvisibles
                    + ", nameTagVisibility=" + nameTagVisibility + ", collisionRule=" + collisionRule + ", color="
                    + color + "]";
        }
    }
}
