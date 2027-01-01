/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.send;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.connection.packet.CurrentPacket;
import ac.rook.protocol.connection.packet.PacketStack;
import ac.rook.protocol.connection.packet.SentPacket;
import ac.rook.protocol.connection.thread.UserThread;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.packet.type.PacketFlow;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;

public final class SendQueue {
    private final ConnectionUser user;
    private final PacketStack stack;
    private final PacketSender sender;
    private final LimitedLogger failures;
    private final List<SentPacket> waiting = new ArrayList<>(0);
    private final Consumer<SentPacket> sendOrLog = this::sendOrLog;

    public SendQueue(ConnectionUser user, PacketStack stack, PacketSender sender, LimitedLogger failures) {
        this.user = user;
        this.stack = stack;
        this.sender = sender;
        this.failures = failures;
    }

    public void send(SentPacket sent) {
        if (sender.stopped()) {
            return;
        }
        UserThread thread = user.thread();
        if (!thread.onThread()) {
            if (thread.idle()) {
                sendInThread(sent);
            } else {
                thread.submit(sent, sendOrLog);
            }
        } else if (!stack.empty() && waits(sent)) {
            waiting.add(sent);
        } else {
            sendNow(sent);
        }
    }

    // a server may respond at once to what it receives, and the response goes behind the packet in hand
    private boolean waits(SentPacket sent) {
        return sent.type().flow() == PacketFlow.SERVERBOUND || stack.containsClientbound() || !sender.accepts(sent);
    }

    private void sendInThread(SentPacket sent) {
        Thread outer = user.thread().enter();
        try {
            sendNow(sent);
        } finally {
            user.thread().exit(outer);
        }
    }

    public void sendNow(SentPacket sent) {
        if (!sender.accepts(sent)) {
            throw new IllegalStateException(rejected(sent));
        }
        if (stack.empty() || !stack.top().changed()) {
            sendAt(sent, stack.nanos());
            return;
        }
        CurrentPacket changed = stack.top();
        Buffer saved = Buffer.wrap(changed.copyOutgoing());
        sendAt(sent, stack.nanos());
        changed.replacement().putBytes(0, saved, 0, saved.length());
    }

    private void sendOrLog(SentPacket sent) {
        sendOrLog(sent, stack.nanos());
    }

    private void sendOrLog(SentPacket sent, long nanos) {
        if (sender.stopped()) {
            return;
        }
        if (sender.accepts(sent)) {
            sendAt(sent, nanos);
        } else {
            failures.log(Level.WARNING, () -> rejected(sent));
        }
    }

    private String rejected(SentPacket sent) {
        return "Failed to send " + sent.type() + " to " + user + " in " + sender.phase(sent);
    }

    private void sendAt(SentPacket sent, long nanos) {
        int mark = mark();
        sender.send(sent, nanos);
        sendWaiting(mark, sent.type().flow(), nanos);
    }

    public int mark() {
        return waiting.size();
    }

    // what was sent while a packet was handled goes right behind it, at its time. Inside another packet only what goes
    // its way does, and the rest waits for that one
    public void sendWaiting(int mark, PacketFlow flow, long nanos) {
        int remaining = mark;
        for (int index = mark; index < waiting.size(); index++) {
            SentPacket sent = waiting.get(index);
            if (!stack.empty() && sent.type().flow() != flow) {
                waiting.set(remaining++, sent);
            } else {
                sendOrLog(sent, nanos);
            }
        }
        while (waiting.size() > remaining) {
            waiting.removeLast();
        }
    }
}
