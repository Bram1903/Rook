/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.list;

import ac.rook.protocol.chat.RemoteChatSession;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.network.profile.GameProfile;
import ac.rook.protocol.network.profile.GameProfileCodec;
import ac.rook.protocol.network.profile.ProfileProperty;
import ac.rook.protocol.network.profile.RemoteChatSessionCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.player.list.EntryPart;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.entity.player.mode.GameModeCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PlayerInfoUpdate extends ClientboundPacket {
    private static final ObjectField<Set<Action>> ACTIONS = new ObjectField<>(0);
    private static final ObjectField<List<Entry>> ENTRIES = new ObjectField<>(1);
    private static final List<Action> FROM_1_21_4 = List.of(
            Action.ADD_PLAYER,
            Action.INITIALIZE_CHAT,
            Action.UPDATE_GAME_MODE,
            Action.UPDATE_LISTED,
            Action.UPDATE_LATENCY,
            Action.UPDATE_DISPLAY_NAME,
            Action.UPDATE_LIST_ORDER,
            Action.UPDATE_HAT);

    public PlayerInfoUpdate(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        Codec<List<ProfileProperty>> from1205 = GameProfileCodec.propertiesFrom1205();
        codecs.from(Release.V1_21_4, line(from1205, FROM_1_21_4));
    }

    // the bit of an action is its place in the list, and its part is read in that order
    private static FieldCodecByProtocol line(Codec<List<ProfileProperty>> properties, List<Action> actions) {
        return protocol -> {
            GameProfileCodec profile = GameProfileCodec.withProperties(null, properties);
            Map<Action, EntryPart<Entry, ?>> parts = parts(profile, protocol);
            List<EntryPart<Entry, ?>> sent = new ArrayList<>();
            for (Action action : actions) {
                sent.add(parts.get(action));
            }
            return new PlayerInfoUpdateFieldCodec(ACTIONS, ENTRIES, actions, sent, profile);
        };
    }

    private static Map<Action, EntryPart<Entry, ?>> parts(GameProfileCodec profileCodec, ProtocolIds protocol) {
        return Map.of(
                Action.ADD_PLAYER,
                new EntryPart<>(
                        new RequiredCodec<>(profileCodec),
                        Entry::profile,
                        (entry, profile) ->
                                entry.withProfile(profile == null ? null : profile.withId(entry.profileId()))),
                Action.INITIALIZE_CHAT,
                new EntryPart<>(
                        new OptionalValueCodec<>(new RemoteChatSessionCodec()),
                        Entry::chatSession,
                        Entry::withChatSession),
                Action.UPDATE_GAME_MODE,
                new EntryPart<>(
                        new RequiredCodec<>(new GameModeCodec()),
                        Entry::gameMode,
                        (entry, gameMode) -> entry.withGameMode(Objects.requireNonNull(gameMode))),
                Action.UPDATE_LISTED,
                new EntryPart<>(
                        new RequiredCodec<>(BoxedCodec.ofBoolean(new BooleanCodec())),
                        Entry::listed,
                        (entry, listed) -> entry.withListed(Objects.requireNonNull(listed))),
                Action.UPDATE_LATENCY,
                new EntryPart<>(
                        new RequiredCodec<>(BoxedCodec.ofInt(new VarIntCodec())),
                        Entry::latency,
                        (entry, latency) -> entry.withLatency(Objects.requireNonNull(latency))),
                Action.UPDATE_DISPLAY_NAME,
                new EntryPart<>(
                        new OptionalValueCodec<>(new TextCodecByProtocol().on(protocol)),
                        Entry::displayName,
                        Entry::withDisplayName),
                Action.UPDATE_LIST_ORDER,
                new EntryPart<>(
                        new RequiredCodec<>(BoxedCodec.ofInt(new VarIntCodec())),
                        Entry::listOrder,
                        (entry, listOrder) -> entry.withListOrder(Objects.requireNonNull(listOrder))),
                Action.UPDATE_HAT,
                new EntryPart<>(
                        new RequiredCodec<>(BoxedCodec.ofBoolean(new BooleanCodec())),
                        Entry::showHat,
                        (entry, showHat) -> entry.withShowHat(Objects.requireNonNull(showHat))));
    }

    public Set<Action> actions() {
        return values.objectAt(ACTIONS);
    }

    public void actions(Set<Action> actions) {
        values.set(ACTIONS, Set.copyOf(actions));
    }

    public List<Entry> entries() {
        return values.objectAt(ENTRIES);
    }

    public void entries(List<Entry> entries) {
        values.set(ENTRIES, List.copyOf(entries));
    }

    // past the skins, chat keys and texts beside them, which cost the most to decode
    public void forEachPlayer(PlayerSink sink) {
        if (values.sent(ACTIONS)
                && values.sent(ENTRIES)
                && values.fieldCodec(ENTRIES) instanceof PlayerInfoUpdateFieldCodec codec) {
            codec.forEachPlayer(values.sentBuffer(), values.sentStart(ENTRIES), sink);
            return;
        }
        boolean adds = actions().contains(Action.ADD_PLAYER);
        boolean setsGameMode = actions().contains(Action.UPDATE_GAME_MODE);
        for (Entry entry : entries()) {
            String name = adds && entry.profile() != null ? entry.profile().name() : null;
            sink.player(entry.profileId(), name, setsGameMode ? entry.gameMode() : null);
        }
    }

    public enum Action {
        ADD_PLAYER,
        INITIALIZE_CHAT,
        UPDATE_GAME_MODE,
        UPDATE_LISTED,
        UPDATE_LATENCY,
        UPDATE_DISPLAY_NAME,
        UPDATE_LIST_ORDER,
        UPDATE_HAT;

        @Override
        public String toString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class Entry {
        private final UUID profileId;
        private final @Nullable GameProfile profile;
        private final boolean listed;
        private final int latency;
        private final GameMode gameMode;
        private final @Nullable Text displayName;
        private final int listOrder;
        private final boolean showHat;
        private final @Nullable RemoteChatSession chatSession;

        private Entry(
                UUID profileId,
                @Nullable GameProfile profile,
                boolean listed,
                int latency,
                GameMode gameMode,
                @Nullable Text displayName,
                int listOrder,
                boolean showHat,
                @Nullable RemoteChatSession chatSession) {
            this.profileId = Objects.requireNonNull(profileId);
            this.profile = profile;
            this.listed = listed;
            this.latency = latency;
            this.gameMode = Objects.requireNonNull(gameMode);
            this.displayName = displayName;
            this.listOrder = listOrder;
            this.showHat = showHat;
            this.chatSession = chatSession;
        }

        public static Entry of(UUID profileId) {
            return new Entry(profileId, null, false, 0, GameMode.SURVIVAL, null, 0, false, null);
        }

        public UUID profileId() {
            return profileId;
        }

        public @Nullable GameProfile profile() {
            return profile;
        }

        public boolean listed() {
            return listed;
        }

        public int latency() {
            return latency;
        }

        public GameMode gameMode() {
            return gameMode;
        }

        public @Nullable Text displayName() {
            return displayName;
        }

        public int listOrder() {
            return listOrder;
        }

        public boolean showHat() {
            return showHat;
        }

        public @Nullable RemoteChatSession chatSession() {
            return chatSession;
        }

        public Entry withProfile(@Nullable GameProfile profile) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withListed(boolean listed) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withLatency(int latency) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withGameMode(GameMode gameMode) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withDisplayName(@Nullable Text displayName) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withListOrder(int listOrder) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withShowHat(boolean showHat) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        public Entry withChatSession(@Nullable RemoteChatSession chatSession) {
            return new Entry(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        @Override
        public boolean equals(@Nullable Object other) {
            return other instanceof Entry entry
                    && entry.profileId.equals(profileId)
                    && Objects.equals(entry.profile, profile)
                    && entry.listed == listed
                    && entry.latency == latency
                    && entry.gameMode == gameMode
                    && Objects.equals(entry.displayName, displayName)
                    && entry.listOrder == listOrder
                    && entry.showHat == showHat
                    && Objects.equals(entry.chatSession, chatSession);
        }

        @Override
        public int hashCode() {
            return Objects.hash(
                    profileId, profile, listed, latency, gameMode, displayName, listOrder, showHat, chatSession);
        }

        @Override
        public String toString() {
            return "Entry[profileId=" + profileId + ", profile=" + profile + ", listed=" + listed + ", latency="
                    + latency + ", gameMode=" + gameMode + ", displayName=" + displayName + ", listOrder="
                    + listOrder + ", showHat=" + showHat + ", chatSession=" + chatSession + "]";
        }
    }
}
