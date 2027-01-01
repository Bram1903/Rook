/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.look;

import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.holder.EitherHolderCodecByProtocol;
import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.registry.holder.HolderCodec;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.music.InstrumentComponent;
import ac.rook.protocol.world.item.component.value.music.InstrumentDefinitionCodec;
import ac.rook.protocol.world.item.component.value.music.JukeboxPlayableCodec;
import ac.rook.protocol.world.item.component.value.music.JukeboxSongDefinitionCodec;
import ac.rook.protocol.world.item.instrument.Instrument;
import ac.rook.protocol.world.item.instrument.InstrumentDefinition;
import ac.rook.protocol.world.item.jukebox.JukeboxSong;
import ac.rook.protocol.world.item.jukebox.JukeboxSongDefinition;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;

import java.util.List;

public final class MusicComponents implements ComponentGroup {
    private final SoundEventCodecByProtocol sound = new SoundEventCodecByProtocol();
    private final TextCodecByProtocol text = TextCodecByProtocol.ofItem();
    private final EitherHolderCodecByProtocol<Holder<Instrument, InstrumentDefinition>> instrumentOrKey =
            EitherHolderCodecByProtocol.ofHolder(this::instrument, Instrument::new);
    private final EitherHolderCodecByProtocol<Holder<JukeboxSong, JukeboxSongDefinition>> songOrKey =
            EitherHolderCodecByProtocol.ofHolder(this::song, JukeboxSong::new);

    // from 1.21.5 through 1.21.11 each names its entry by vanilla's holder of it or by its identifier
    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.INSTRUMENT,
                        protocol -> new MappedCodec<>(
                                byKeyBetween1215And12111(protocol.protocol())
                                        ? instrumentOrKey.on(protocol)
                                        : instrument(protocol),
                                InstrumentComponent::new,
                                InstrumentComponent::instrument),
                        null),
                new ComponentCodec<>(
                        DataComponentType.JUKEBOX_PLAYABLE,
                        protocol -> new JukeboxPlayableCodec(
                                protocol.protocol().isBefore(Release.V26_1) ? songOrKey.on(protocol) : song(protocol),
                                protocol.protocol().isBefore(Release.V1_21_5)),
                        null));
    }

    private static boolean byKeyBetween1215And12111(Protocol protocol) {
        return protocol.isAtLeast(Release.V1_21_5) && protocol.isBefore(Release.V26_1);
    }

    private Codec<Holder<Instrument, InstrumentDefinition>> instrument(ProtocolIds protocol) {
        Protocol number = protocol.protocol();
        InstrumentDefinitionCodec definition =
                new InstrumentDefinitionCodec(sound.on(protocol), number.isAtLeast(Release.V26_3), text.on(protocol));
        return HolderCodec.inPlace(protocol.registries().registry(Registries.INSTRUMENT), definition);
    }

    // vanilla of 1.21.4 holds a song only with its key, so it fails on one sent in place
    private Codec<Holder<JukeboxSong, JukeboxSongDefinition>> song(ProtocolIds protocol) {
        if (protocol.protocol().isBefore(Release.V1_21_5)) {
            return HolderCodec.withoutDefinition(protocol.registries().registry(Registries.JUKEBOX_SONG));
        }
        return HolderCodec.inPlace(
                protocol.registries().registry(Registries.JUKEBOX_SONG),
                new JukeboxSongDefinitionCodec(sound.on(protocol), text.on(protocol)));
    }
}
