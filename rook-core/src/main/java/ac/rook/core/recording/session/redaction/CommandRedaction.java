/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.redaction;

import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketType;

import java.util.Map;
import java.util.function.Consumer;

// of a command only its name stays, as a password is one as well
final class CommandRedaction {

    private CommandRedaction() {}

    static void collect(Map<PacketType<?>, PacketChange> changes) {
        changes.put(
                Play.Serverbound.CHAT_COMMAND,
                PacketChange.of(Play.Serverbound.CHAT_COMMAND, chat -> onlyName(chat.command(), chat::command)));
        changes.put(
                Play.Serverbound.CHAT_COMMAND_SIGNED,
                PacketChange.of(Play.Serverbound.CHAT_COMMAND_SIGNED, chat -> onlyName(chat.command(), chat::command)));
        changes.put(
                Play.Serverbound.COMMAND_SUGGESTION,
                PacketChange.of(
                        Play.Serverbound.COMMAND_SUGGESTION,
                        suggestion -> onlyName(suggestion.command(), suggestion::command)));
    }

    private static boolean onlyName(String command, Consumer<String> change) {
        int end = command.indexOf(' ');
        if (end >= 0) {
            change.accept(command.substring(0, end));
        }
        return end >= 0;
    }
}
