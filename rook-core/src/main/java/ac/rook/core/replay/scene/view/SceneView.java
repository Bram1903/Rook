/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.view;

import ac.rook.core.replay.playback.PlaybackClock;
import ac.rook.core.replay.playback.PlaybackSpeed;
import ac.rook.core.replay.playback.ReplayView;
import ac.rook.core.replay.playback.alert.RecordedAlert;
import ac.rook.core.replay.recording.entry.RecordedPacket;
import ac.rook.core.replay.scene.Scene;
import ac.rook.core.replay.scene.SceneBuilder;
import ac.rook.core.replay.scene.SceneChange;
import ac.rook.core.replay.scene.SceneContext;
import ac.rook.core.replay.scene.camera.RecordedColliders;
import ac.rook.core.replay.scene.camera.SceneRange;
import ac.rook.core.replay.scene.camera.ThirdPersonCamera;
import ac.rook.core.replay.scene.camera.ViewerPath;
import ac.rook.core.replay.scene.update.SceneUpdates;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import ac.rook.protocol.packet.ClientboundPacket;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

// on the replay's thread, unless noted
public final class SceneView implements ReplayView {

    private final SceneContext context;
    private final SceneBuilder scenes;
    private final ViewerTicks ticks;

    @Getter
    private final Scene firstScene;

    @Getter
    private final HudView hud;

    private RecordedWorld world;
    private RecordedColliders colliders;
    private ThirdPersonCamera thirdPerson;
    private SceneUpdates updates;

    // on any thread
    @Getter
    private volatile SceneRange range;

    private volatile Consumer<RecordedAlert> alertListener = _ -> {};
    private volatile @Nullable SceneOutput output;
    private volatile boolean stopped;

    private SceneView(SceneContext context, RecordedWorld world, Scene firstScene) {
        this.context = context;
        this.scenes = new SceneBuilder(context);
        this.ticks = new ViewerTicks(context.rookProtocol());
        this.firstScene = firstScene;
        this.hud = new HudView(context);
        this.world = world;
        this.colliders = new RecordedColliders(context, world);
        this.thirdPerson = new ThirdPersonCamera(context, colliders);
        this.updates = new SceneUpdates(context, world);
        this.range = rangeAround(world.playerPosition().orElseThrow());
    }

    public static Optional<SceneView> open(SceneContext context, RecordedWorld world) throws IOException {
        Optional<Scene> scene = new SceneBuilder(context).build(world);
        if (scene.isEmpty()) {
            return Optional.empty();
        }
        Scene shown = context.viewer().translation().translate(scene.get());
        return Optional.of(new SceneView(context, world, shown));
    }

    // on any thread. The replay may have ended while they came in
    public void showOn(SceneOutput viewerOutput, Consumer<RecordedAlert> alerts) {
        alertListener = alerts;
        output = context.viewer().translation().wrap(viewerOutput);
        if (stopped) {
            stop();
        }
    }

    public boolean blocks(ViewerPath path) {
        return path.bodies().stream().anyMatch(colliders::collides);
    }

    @Override
    public boolean entered() {
        return output != null;
    }

    @Override
    public boolean ready() {
        SceneOutput shown = output;
        return shown != null && shown.ready();
    }

    @Override
    public void onPacket(RecordedPacket packet, PlaybackSpeed speed) {
        updates.onPacket(packet, speed);
        hud.onPacket(packet, world);
    }

    @Override
    public void onAlert(RecordedAlert alert) {
        alertListener.accept(alert);
    }

    @Override
    public void update(PlaybackClock clock) throws IOException {
        SceneOutput shown = Objects.requireNonNull(output);
        hud.update(world, shown);
        if (!updates.over()) {
            play(shown, clock);
        } else if (updates.nextSceneReady()) {
            showNextScene(shown);
        }
        EntityPosition player = world.playerPosition().orElse(range.player());
        if (!player.equals(range.player()) || world.session().viewDistance() != range.viewDistance()) {
            range = rangeAround(player);
        }
    }

    @Override
    public void seek(RecordedWorld to) throws IOException {
        SceneOutput shown = Objects.requireNonNull(output);
        boolean sameHud = to.session().hud().equals(world.session().hud());
        Optional<SceneChange> change = updates.over() ? Optional.empty() : scenes.change(world, to);
        world = to;
        colliders = new RecordedColliders(context, to);
        thirdPerson = new ThirdPersonCamera(context, colliders);
        range = rangeAround(to.playerPosition().orElse(range.player()));
        if (change.isPresent()) {
            shown.change(change.get());
            if (!sameHud) {
                hud.renew(to, shown);
            }
            followScene();
        } else {
            showNextScene(shown);
        }
    }

    @Override
    public void stop() {
        stopped = true;
        SceneOutput shown = output;
        if (shown != null) {
            shown.stop();
        }
    }

    private void play(SceneOutput shown, PlaybackClock clock) throws IOException {
        List<ClientboundPacket> packets = updates.take(clock.speed());
        packets.addAll(ticks.follow(clock));
        if (!packets.isEmpty()) {
            shown.play(packets);
        }
    }

    private void showNextScene(SceneOutput shown) throws IOException {
        Optional<Scene> scene = context.viewer().shows(world) ? scenes.build(world) : Optional.empty();
        if (scene.isEmpty()) {
            shown.stop();
            return;
        }
        shown.show(scene.get());
        hud.renew(world, shown);
        followScene();
    }

    private SceneRange rangeAround(EntityPosition player) {
        return new SceneRange(
                player, thirdPerson.behind(player), world.session().viewDistance());
    }

    private void followScene() {
        updates = new SceneUpdates(context, world);
        ticks.newScene();
    }
}
