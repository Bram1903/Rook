/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.view.ShownReplay;
import ac.rook.core.replay.viewer.ReplayRequest;
import ac.rook.core.replay.viewer.camera.Camera;
import ac.rook.core.replay.viewer.camera.Noclip;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.client.ViewerMovement;
import ac.rook.core.replay.viewer.client.ViewerPosition;
import ac.rook.core.replay.viewer.control.Controls;
import ac.rook.core.replay.viewer.control.Hotbar;
import ac.rook.core.replay.viewer.control.PredictionCorrections;
import ac.rook.core.replay.viewer.hud.ReplayHud;
import ac.rook.core.replay.viewer.screen.SceneScreen;
import ac.rook.core.replay.viewer.screen.ServerGui;
import ac.rook.core.replay.viewer.stage.leave.LeavingStage;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.clientbound.player.PlayerCombatKill;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.player.state.ClientTickEnd;
import ac.rook.protocol.user.ProtocolUser;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.List;

// the server's packets stop here and the replay's take their place
public final class WatchingStage implements ViewerStage {

    private final ViewerStages stages;
    private final ShownReplay replay;
    private final ViewerClient client;
    private final ViewerPosition position;
    private final SceneScreen screen;
    private final ViewerMovement movement;
    private final Camera camera;
    private final Noclip noclip;
    private final Controls controls;
    private final PredictionCorrections predictions;
    private final ServerGui serverGui;

    @Getter(AccessLevel.PACKAGE)
    private final ReplayHud hud;

    public WatchingStage(ViewerStages stages) {
        ReplayRequest request = stages.request();
        ProtocolUser user = stages.player().user();
        Hotbar hotbar = new Hotbar(stages.rookProtocol(), user.data(), request.controlNames());

        this.stages = stages;
        this.replay = request.replay();
        this.client = new ViewerClient(stages.rookProtocol(), user);
        this.position = new ViewerPosition(client);
        this.screen = new SceneScreen(client, position, hotbar);
        this.movement = new ViewerMovement(client, position);
        this.camera = new Camera(client, position, replay.view());
        this.noclip = new Noclip(client, movement, replay, this::execute);
        this.controls = new Controls(replay.replay(), hotbar, request.server()::openGui, this::leave);
        this.predictions = new PredictionCorrections(client, hotbar);
        this.serverGui = new ServerGui(client, hotbar);
        this.hud = new ReplayHud(client, stages.connection().serverHud());
    }

    @Override
    public void start() {
        show(replay.view().firstScene());
        replay.view().showOn(new WatchingOutput(this, screen), stages.request().server()::alert);
    }

    // on any thread, and nothing once they left
    void execute(Runnable task) {
        stages.rookProtocol().execute(stages.player().user(), () -> {
            if (stages.current() == this) {
                task.run();
            }
        });
    }

    void show(Scene scene) {
        serverGui.dropped();
        movement.newLevel();
        camera.newScene(scene.camera());
        screen.show(scene);
    }

    void change(SceneChange change) {
        screen.change(change, camera.afterChange());
    }

    void play(List<ClientboundPacket> packets) {
        client.send(packets);
    }

    @Override
    public void leave() {
        client.removePlayers();
        hud.hide();
        replay.stop();
        stages.next(new LeavingStage(stages));
    }

    @Override
    public void switchView() {
        camera.switchView();
    }

    @Override
    public void goToPlayer() {
        camera.goToPlayer();
    }

    @Override
    public boolean asPlayer() {
        return camera.asPlayer();
    }

    @Override
    public void toClient(ClientboundPacket packet, ListenContext context) {
        if (serverGui.toClient(packet)) {
            return;
        }
        context.cancel();
        if (packet instanceof PlayerPosition || packet instanceof Respawn || packet instanceof PlayerCombatKill) {
            leave();
        }
    }

    @Override
    public void toServer(ServerboundPacket packet, ListenContext context) {
        if (serverGui.toServer(packet)) {
            return;
        }
        ViewerStage.stop(packet, context);
        position.onPacket(packet);
        movement.onPacket(packet);
        controls.onPacket(packet);
        camera.onPacket(packet);
        predictions.onPacket(packet);
        if (packet instanceof ClientTickEnd) {
            tickPassed();
        }
    }

    @Override
    public void acceptTeleportation(AcceptTeleportation packet, ListenContext context) {
        position.accept(packet);
    }

    @Override
    public void chunkBatchReceived() {
        screen.batchReceived();
    }

    private void tickPassed() {
        noclip.tickEnd();
        if (screen.finishesLoading()) {
            camera.sceneLoaded();
        } else if (screen.ready()) {
            camera.follow();
        }
    }
}
