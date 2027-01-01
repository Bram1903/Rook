/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player;

import ac.rook.core.check.Checks;
import ac.rook.core.check.violation.Violations;
import ac.rook.core.entity.Entities;
import ac.rook.core.entity.info.PlayerInfos;
import ac.rook.core.entity.info.Teams;
import ac.rook.core.exemption.Exemptions;
import ac.rook.core.mitigation.cancel.PacketCancelProcessor;
import ac.rook.core.mitigation.cancel.server.ServerHold;
import ac.rook.core.mitigation.limit.LimitProcessor;
import ac.rook.core.mitigation.limit.reached.DeniedGlideLimit;
import ac.rook.core.mitigation.limit.reached.DeniedPlacementLimit;
import ac.rook.core.mitigation.limit.reached.LoadingPushLimit;
import ac.rook.core.mitigation.limit.reached.UnloadedChunkLimit;
import ac.rook.core.mitigation.running.MitigationProcessor;
import ac.rook.core.player.action.aim.eye.Eye;
import ac.rook.core.player.action.aim.pick.PickRules;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.attack.strength.AttackStrength;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.core.player.action.block.hit.UnloadedChunkClicks;
import ac.rook.core.player.action.click.ClickLimit;
import ac.rook.core.player.action.combat.Combat;
import ac.rook.core.player.action.use.ItemUses;
import ac.rook.core.player.client.ClientSettings;
import ac.rook.core.player.client.OperatorHistory;
import ac.rook.core.player.client.load.ClientLoad;
import ac.rook.core.player.client.mod.ClientMods;
import ac.rook.core.player.client.mod.lunar.InventoryReports;
import ac.rook.core.player.client.mod.marlow.crystal.CrystalAim;
import ac.rook.core.player.client.mod.marlow.crystal.HiddenCrystals;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.client.tick.order.TickOrder;
import ac.rook.core.player.connection.latency.Latency;
import ac.rook.core.player.connection.limit.ConnectionLimits;
import ac.rook.core.player.connection.response.ChunkBatches;
import ac.rook.core.player.connection.response.KeepAlives;
import ac.rook.core.player.connection.tick.ServerTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.connection.update.PendingUpdates;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.menu.SignEditors;
import ac.rook.core.player.replica.level.ClientLevel;
import ac.rook.core.player.replica.level.Weather;
import ac.rook.core.player.replica.movement.glide.FireworkRockets;
import ac.rook.core.player.replica.movement.glide.Glider;
import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.roar.StunnedRavagers;
import ac.rook.core.player.replica.movement.rotation.PendingRotations;
import ac.rook.core.player.replica.movement.rotation.SentRotations;
import ac.rook.core.player.replica.movement.spin.SpinAttack;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.core.player.replica.movement.velocity.Velocity;
import ac.rook.core.player.replica.status.abilities.Abilities;
import ac.rook.core.player.replica.status.attributes.Attributes;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.player.replica.status.food.Food;
import ac.rook.core.player.replica.status.gamemode.PlayerGameMode;
import ac.rook.core.player.replica.status.health.Health;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.mount.Steering;
import ac.rook.core.recording.Recording;
import ac.rook.core.simulation.SimulationEngine;
import ac.rook.core.state.SplitState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.chunk.SectionStore;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import lombok.Getter;
import lombok.Setter;

@Getter
public final class RookPlayer {

    private final ProtocolUser user;
    private final Recording recording;
    private final Transactions transactions;
    private final ClientLevel level;
    private final ClientTicks ticks;
    private final ServerTicks serverTicks;
    private final Positions positions = new Positions();
    private final TickOrder tickOrder = new TickOrder(positions);
    private final Teleports teleports = new Teleports();
    private final PlayerGameMode gameMode;
    private final Abilities abilities;
    private final Attributes attributes;
    private final Effects effects;
    private final Food food;
    private final Health health;
    private final Keys keys;
    private final ClientLoad clientLoad;
    private final Flags flags;
    private final PendingUpdates<Velocity> velocities;
    private final Eye eye;
    private final Vehicle vehicle;
    private final SentRotations rotations;
    private final PendingRotations pendingRotations = new PendingRotations();
    private final Inventory inventory;
    private final SignEditors signEditors;
    private final ChunkBatches chunkBatches;
    private final KeepAlives keepAlives;
    private final ClientSettings settings = new ClientSettings();
    private final ClientMods mods = new ClientMods();
    private final InventoryReports inventoryReports = new InventoryReports();
    private final OperatorHistory operatorHistory;
    private final Steering steering;
    private final Weather weather;
    private final SpinAttack spinAttack;
    private final AttackStrength attackStrength = new AttackStrength();
    private final Glider glider;
    private final FireworkRockets fireworkRockets;
    private final StunnedRavagers stunnedRavagers = new StunnedRavagers();
    private final Combat combat = new Combat();
    private final EntityHits attacks = new EntityHits();
    private final EntityHits interactions = new EntityHits();
    private final Latency latency;
    private final ConnectionLimits connectionLimits;
    private final ClickLimit clickLimit;
    private final DeniedPlacementLimit deniedPlacementLimit;
    private final DeniedGlideLimit deniedGlideLimit;
    private final LoadingPushLimit loadingPushLimit;
    private final UnloadedChunkLimit unloadedChunkLimit;
    private final UnloadedChunkClicks unloadedChunkClicks;
    private final Dig dig = new Dig();
    private final BlockHits blockHits = new BlockHits();
    private final ItemUses itemUses = new ItemUses();
    private final HiddenCrystals hiddenCrystals = new HiddenCrystals();
    private final PickRules pickRules;
    private final PacketWorld world;
    private final Entities entities = new Entities();
    private final PlayerInfos playerInfos;
    private final Teams teams;
    private final SplitState<Boolean> carriesEntity;
    private final SimulationEngine simulation;
    private final Trackers trackers;
    private final Exemptions exemptions;
    private final Violations violations;
    private final Checks checks;
    private final MitigationProcessor mitigations;
    private final LimitProcessor limits;
    private final ServerHold serverHold = new ServerHold();
    private final PacketCancelProcessor packetCancels;

    @Setter
    private volatile boolean disconnected;

    RookPlayer(ProtocolUser user, Recording recording, SectionStore sections, PlayerServices services) {
        this.user = user;
        this.recording = recording;
        this.transactions = new Transactions(this, services.rookProtocol(), services.pingIds());
        this.velocities = new PendingUpdates<>(transactions);
        this.level = new ClientLevel(user);
        this.ticks = new ClientTicks(transactions);
        this.serverTicks = new ServerTicks(this);
        this.gameMode = new PlayerGameMode(transactions);
        this.abilities = new Abilities(transactions);
        this.attributes = new Attributes(transactions, user.data(), user.protocol());
        this.effects = new Effects(transactions);
        this.food = new Food(transactions, abilities);
        this.health = new Health(transactions, ticks);
        this.keys = new Keys(transactions);
        this.clientLoad = new ClientLoad(transactions, ticks, user.protocol());
        this.flags = new Flags(transactions);
        this.eye = new Eye(user.data(), attributes.appliedScale());
        this.vehicle = new Vehicle(transactions, attributes.appliedScale(), user);
        this.rotations = new SentRotations(positions, vehicle, user);
        this.inventory = new Inventory(transactions, user.data());
        this.signEditors = new SignEditors(transactions);
        this.chunkBatches = new ChunkBatches(transactions);
        this.keepAlives = new KeepAlives(transactions, ticks);
        this.operatorHistory = new OperatorHistory(user);
        this.steering = new Steering(vehicle, inventory);
        this.weather = new Weather(transactions);
        this.spinAttack = new SpinAttack(transactions);
        this.glider = new Glider(inventory);
        this.fireworkRockets = new FireworkRockets(transactions);
        this.latency = new Latency(this);
        this.connectionLimits = new ConnectionLimits(this, services.config(), services.mitigationActions());
        this.clickLimit = new ClickLimit(this, services.config());
        this.deniedPlacementLimit = new DeniedPlacementLimit(this);
        this.deniedGlideLimit = new DeniedGlideLimit(this);
        this.loadingPushLimit = new LoadingPushLimit(this);
        this.unloadedChunkLimit = new UnloadedChunkLimit(this);
        this.unloadedChunkClicks = new UnloadedChunkClicks(this);
        this.pickRules = new CrystalAim(this);
        this.world = new PacketWorld(user, transactions, ticks, positions, inventory, vehicle, sections);
        this.playerInfos = new PlayerInfos(transactions, user.uniqueId());
        this.teams = new Teams(transactions, entities, user.name());
        this.carriesEntity = transactions.splitState(false);
        this.simulation = new SimulationEngine(
                user.protocol(), () -> services.config().current().simulation());
        this.trackers = Trackers.of(this, sections, services);
        this.exemptions = new Exemptions(this, services.violationListener());
        this.violations = new Violations(this, services.registry(), services.config(), services.violationListener());
        this.checks = new Checks(this, services.registry(), services.config(), services.violationListener());
        this.mitigations = new MitigationProcessor(
                this,
                services.registry(),
                services.config(),
                services.mitigationListener(),
                services.mitigationActions(),
                services.rookProtocol());
        this.limits = new LimitProcessor(this, services.rookProtocol(), services.mitigationListener());
        this.packetCancels = new PacketCancelProcessor(this, services.mitigationActions());
    }

    // MultiPlayerGameMode reads the game mode for it through 1.21.4 and Abilities.instabuild from 1.21.5
    public boolean mayBeCreative() {
        return gameMode.is(GameMode.CREATIVE).canBeTrue()
                || abilities.instabuild().is(true).canBeTrue();
    }

    public boolean isOwn(int entityId, AfterContext context) {
        return !context.cancelled() && entityId == user.entityId();
    }

    public void queueToPrePing(Runnable task) {
        transactions.queueToPrePing(task);
    }

    public void queueToPostPing(Runnable task) {
        transactions.queueToPostPing(task);
    }

    public void queueToTickEnd(int ticks, Runnable task) {
        this.ticks.queueToTickEnd(ticks, task);
    }
}
