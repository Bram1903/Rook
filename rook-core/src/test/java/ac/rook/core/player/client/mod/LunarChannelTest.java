/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.impl.inventory.open.screen.InventoryClosed;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.check.registry.RegisteredCheck;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.mod.ListedMod;
import ac.rook.protocol.network.payload.type.PayloadType;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.dimension.Dimension;
import ac.rook.protocol.world.dimension.DimensionType;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.level.CommonPlayerSpawnInfo;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

// the messages of the client are written by apollo-protos, the library of Lunar Client
class LunarChannelTest {

    private static final String HANDSHAKE =
            "Ckd0eXBlLmdvb2dsZWFwaXMuY29tL2x1bmFyY2xpZW50LmFwb2xsby5wbGF5ZXIudjEuUGxheWVySGFuZHNoYWtlTWVz"
                    + "c2FnZRIREg8aDXYyLjIyLjM0LTI2MzY=";
    // ships freecam, and the player added MouseTweaks
    private static final String FIRST_PAGE =
            "Ckp0eXBlLmdvb2dsZWFwaXMuY29tL2x1bmFyY2xpZW50LmFwb2xsby5tb2RzZXR0aW5nLnYxLkluc3RhbGxlZE1vZHNS"
                    + "ZXNwb25zZRJTCiQyZjhmMWQzZS02YzFiLTRjNTktOWEwZS01ZDJmNmE3YjhjOWQYAiIQCAESDAoHZnJlZWNhbRIBMSIX"
                    + "CAISEwoLTW91c2VUd2Vha3MSBDIuMjg=";
    // the player added socd
    private static final String LAST_PAGE =
            "Ckp0eXBlLmdvb2dsZWFwaXMuY29tL2x1bmFyY2xpZW50LmFwb2xsby5tb2RzZXR0aW5nLnYxLkluc3RhbGxlZE1vZHNS"
                    + "ZXNwb25zZRI7CiQyZjhmMWQzZS02YzFiLTRjNTktOWEwZS01ZDJmNmE3YjhjOWQQARgCIg8IBBILCgRzb2NkEgMxLjA=";

    private static final String OPEN =
            "ClV0eXBlLmdvb2dsZWFwaXMuY29tL2x1bmFyY2xpZW50LmFwb2xsby5wYWNrZXRlbnJpY2htZW50LnYxLlBsYXllcklu"
                    + "dmVudG9yeU9wZW5NZXNzYWdl";
    private static final String CLOSE =
            "ClZ0eXBlLmdvb2dsZWFwaXMuY29tL2x1bmFyY2xpZW50LmFwb2xsby5wYWNrZXRlbnJpY2htZW50LnYxLlBsYXllcklu"
                    + "dmVudG9yeUNsb3NlTWVzc2FnZQ==";

    private static final CheckRegistry REGISTRY =
            new CheckRegistry(List.of(new RegisteredCheck(InventoryClosed.INFO, InventoryClosed::new)));
    private static final Pattern REQUEST = Pattern.compile("InstalledModsRequest.{4}([0-9a-f-]{36})", Pattern.DOTALL);

    private final ViolationLog violations = new ViolationLog();
    private final PlaySession session = session(Map.of());

    @Test
    void theModsThePlayerAddedAreFoundOnceTheClientListsThem() {
        PlaySession session = session(Map.of(
                "mods.Freecam.mod-ids",
                "freecam",
                "mods.MouseTweaks.mod-ids",
                "mousetweaks",
                "mods.SOCD.mod-ids",
                "socd"));
        register(session);
        assertThat(sent(session)).contains("minecraft:register").doesNotContain("mod_setting");

        payload(session, bytes(HANDSHAKE));
        Matcher request = REQUEST.matcher(sent(session));
        assertThat(request.find()).isTrue();
        assertThat(sent(session).indexOf("mod_setting")).isBetween(0, request.start());

        payload(session, bytes(FIRST_PAGE));
        payload(session, response(FIRST_PAGE, request.group(1)));
        payload(session, response(LAST_PAGE, request.group(1)));
        session.tickEnd();

        assertThat(session.player().mods().found()).extracting(ListedMod::name).containsExactly("MouseTweaks", "SOCD");
    }

    @Test
    void aClickNeedsAnOpenReportOnceTheClientIsKnownToSendThem() {
        proved();
        click();
        assertThat(violations.lines())
                .as("may be open since before the reports")
                .isEmpty();

        walk();
        payload(session, bytes(OPEN));
        click();
        session.tickEnd();
        click();
        payload(session, bytes(CLOSE));
        assertThat(violations.lines()).isEmpty();

        click();
        flagsBehindTheNextResponse();
    }

    @Test
    void aClientThatReportsNothingIsKnownToHaveNoScreenOnceItWalks() {
        proved();
        walk();
        click();

        flagsBehindTheNextResponse();
    }

    @Test
    void aClientThatNeverRespondedIsNotKnownToReport() {
        register(session);
        payload(session, bytes(HANDSHAKE));
        payload(session, bytes(FIRST_PAGE));
        walk();
        click();

        assertThat(violations.lines()).isEmpty();
    }

    @Test
    void theReportsAreTurnedOnAgainBehindAnotherPluginThatChangesThem() {
        proved();
        walk();
        session.packetsToClient().clear();
        session.sendToClient(
                Play.Clientbound.CUSTOM_PAYLOAD,
                payload -> payload.payload(
                        PayloadType.bytes(Identifier.parse("lunar:apollo")),
                        "packet_enrichment".getBytes(StandardCharsets.UTF_8)));
        assertThat(sent(session))
                .contains("player-inventory-open")
                .as("each may get another handshake")
                .doesNotContain("minecraft:register");
        click();
        assertThat(violations.lines()).isEmpty();

        respond();
        walk();
        click();
        flagsBehindTheNextResponse();
    }

    @Test
    void aRespawnStartsOver() {
        proved();
        walk();
        session.sendToClient(Play.Clientbound.RESPAWN, respawn -> {
            respawn.commonPlayerSpawnInfo(
                    CommonPlayerSpawnInfo.of(DimensionType.OVERWORLD).withDimension(Dimension.OVERWORLD));
            respawn.dataToKeep(Set.of());
        });
        click();

        assertThat(violations.lines()).isEmpty();
    }

    // the click before was the first without a report
    private void flagsBehindTheNextResponse() {
        assertThat(violations.lines()).isEmpty();
        respond();
        click();
        assertThat(violations.lines())
                .as("may be open since before the reports")
                .isEmpty();

        walk();
        click();
        assertThat(violations.lines())
                .startsWith("flag Inventory (Closed) 1 Lunar Client did not report an open inventory");
    }

    private void proved() {
        register(session);
        payload(session, bytes(HANDSHAKE));
        respond();
    }

    // to the newest request
    private void respond() {
        List<String> ids = REQUEST.matcher(sent(session))
                .results()
                .map(request -> request.group(1))
                .toList();
        assertThat(ids).isNotEmpty();
        payload(session, response(LAST_PAGE, ids.getLast()));
    }

    private void walk() {
        session.serverTick();
        List<Integer> sent = List.copyOf(session.pings());
        session.pings().clear();
        sent.forEach(session::pong);
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY.withForward(true)));
        session.tickEnd();
        session.send(Play.Serverbound.PLAYER_INPUT, input -> input.input(Input.EMPTY));
        session.tickEnd();
    }

    private void click() {
        session.send(Play.Serverbound.CONTAINER_CLICK, click -> {
            click.containerId(0);
            click.slot(9);
            click.containerInput(ContainerInput.PICKUP);
            click.carriedItem(HashedStack.EMPTY);
            click.changedSlots(Map.of());
        });
    }

    private PlaySession session(Map<String, String> settings) {
        ConfigHolder config = new ConfigHolder(RookConfig.of(REGISTRY, settings));
        return new PlaySession(Release.V1_21_11, REGISTRY, config, violations);
    }

    private static void register(PlaySession session) {
        session.send(
                Play.Serverbound.CUSTOM_PAYLOAD,
                payload -> payload.payload("minecraft:register", "lunar:apollo".getBytes(StandardCharsets.UTF_8)));
    }

    private static void payload(PlaySession session, byte[] message) {
        session.send(Play.Serverbound.CUSTOM_PAYLOAD, payload -> payload.payload("lunar:apollo", message));
    }

    private static String sent(PlaySession session) {
        StringBuilder sent = new StringBuilder();
        for (byte[] packet : session.packetsToClient()) {
            sent.append(new String(packet, StandardCharsets.ISO_8859_1));
        }
        return sent.toString();
    }

    private static byte[] response(String page, String requestId) {
        return new String(bytes(page), StandardCharsets.ISO_8859_1)
                .replaceFirst("[0-9a-f-]{36}", requestId)
                .getBytes(StandardCharsets.ISO_8859_1);
    }

    private static byte[] bytes(String base64) {
        return Base64.getDecoder().decode(base64);
    }
}
