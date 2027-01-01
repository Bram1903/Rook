/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player;

import ac.rook.core.entity.riding.PassengerTracker;
import ac.rook.core.entity.tracker.EntityDataTracker;
import ac.rook.core.entity.tracker.EntityMoveTracker;
import ac.rook.core.entity.tracker.EntityTracker;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.core.player.action.attack.AttackTracker;
import ac.rook.core.player.action.attack.strength.AttackStrengthTracker;
import ac.rook.core.player.action.block.dig.DigTracker;
import ac.rook.core.player.action.block.hit.BlockHitTracker;
import ac.rook.core.player.action.combat.CombatTracker;
import ac.rook.core.player.client.load.ClientLoadTracker;
import ac.rook.core.player.client.mod.ModTracker;
import ac.rook.core.player.client.mod.marlow.crystal.CrystalTracker;
import ac.rook.core.player.replica.inventory.InventoryTracker;
import ac.rook.core.player.replica.level.WeatherTracker;
import ac.rook.core.player.replica.movement.fishing.FishingHookTracker;
import ac.rook.core.player.replica.movement.glide.FireworkRocketTracker;
import ac.rook.core.player.replica.movement.input.InputTracker;
import ac.rook.core.player.replica.movement.position.PositionTracker;
import ac.rook.core.player.replica.movement.roar.RavagerTracker;
import ac.rook.core.player.replica.movement.rotation.RotationTracker;
import ac.rook.core.player.replica.movement.spin.SpinAttackTracker;
import ac.rook.core.player.replica.movement.velocity.VelocityTracker;
import ac.rook.core.player.replica.status.abilities.AbilitiesTracker;
import ac.rook.core.player.replica.status.attributes.AttributeTracker;
import ac.rook.core.player.replica.status.effects.EffectsTracker;
import ac.rook.core.player.replica.status.effects.StewTracker;
import ac.rook.core.player.replica.status.flags.FlagsTracker;
import ac.rook.core.player.replica.status.food.FoodTracker;
import ac.rook.core.player.replica.status.gamemode.GameModeTracker;
import ac.rook.core.player.replica.status.health.HealthTracker;
import ac.rook.core.player.replica.vehicle.VehicleTracker;
import ac.rook.core.player.replica.vehicle.mount.MountTracker;
import ac.rook.core.player.replica.vehicle.move.VehicleMoveTracker;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdateTracker;
import ac.rook.core.simulation.environment.TickBuilder;
import ac.rook.core.world.WorldTracker;
import ac.rook.core.world.border.WorldBorderTracker;
import ac.rook.core.world.chunk.SectionStore;
import lombok.Getter;

@Getter
public final class Trackers {

    private final PositionTracker position;
    private final RotationTracker rotation;
    private final AbilitiesTracker abilities;
    private final GameModeTracker gameMode;
    private final AttributeTracker attribute;
    private final EffectsTracker effects;
    private final StewTracker stew;
    private final FoodTracker food;
    private final HealthTracker health;
    private final InputTracker input;
    private final ClientLoadTracker clientLoad;
    private final FlagsTracker flags;
    private final VelocityTracker velocity;
    private final VehicleTracker vehicle;
    private final VehicleMoveTracker vehicleMove;
    private final InventoryTracker inventory;
    private final Pick pick;
    private final AttackTracker attack;
    private final CombatTracker combat;
    private final DigTracker dig;
    private final BlockHitTracker blockHit;
    private final CrystalTracker crystal;
    private final WorldTracker world;
    private final WorldBorderTracker border;
    private final PassengerTracker passengers;
    private final EntityTracker entity;
    private final EntityMoveTracker entityMove;
    private final EntityDataTracker entityData;
    private final FishingHookTracker fishingHook;
    private final WeatherTracker weather;
    private final SpinAttackTracker spinAttack;
    private final AttackStrengthTracker attackStrength;
    private final FireworkRocketTracker fireworkRocket;
    private final RavagerTracker ravager;
    private final VehicleUpdateTracker vehicleUpdate;
    private final MountTracker mount;
    private final ModTracker mods;
    private final TickBuilder simulation;

    private Trackers(RookPlayer player, SectionStore sections, PlayerServices services) {
        PlayerContext entityContext = new PlayerContext(player);

        this.position = new PositionTracker(
                player.positions(),
                player.rotations(),
                player.teleports(),
                player.transactions(),
                player.velocities(),
                player.entities(),
                player.user().protocol());
        this.rotation = new RotationTracker(
                player.rotations(),
                player.pendingRotations(),
                player.positions(),
                player.vehicle(),
                player.transactions());
        this.abilities = new AbilitiesTracker(player.abilities(), player.playerInfos());
        this.gameMode = new GameModeTracker(player.gameMode().state(), abilities);
        this.attribute = new AttributeTracker(player);
        this.effects = new EffectsTracker(player);
        this.stew = new StewTracker(player);
        this.food = new FoodTracker(player);
        this.health = new HealthTracker(player);
        this.input = new InputTracker(player.keys(), player.user().protocol());
        this.clientLoad =
                new ClientLoadTracker(player.clientLoad(), player.transactions(), player.ticks(), player.teleports());
        this.flags = new FlagsTracker(player);
        this.velocity = new VelocityTracker(player);
        this.vehicle = new VehicleTracker(player.vehicle(), player.teleports(), player.transactions(), player.ticks());
        this.vehicleMove =
                new VehicleMoveTracker(player.vehicle().moves(), player.vehicle(), player.keys(), player.steering());
        this.inventory = new InventoryTracker(player);
        this.pick = new Pick(player);
        this.attack = new AttackTracker(player, pick);
        this.combat = new CombatTracker(player);
        this.dig = new DigTracker(player);
        this.blockHit = new BlockHitTracker(player, pick);
        this.crystal = new CrystalTracker(player);
        this.world = new WorldTracker(player, player.world(), sections, services.rookProtocol(), pick.eyes());
        this.border =
                new WorldBorderTracker(player.world().border(), player.user().protocol());
        this.passengers = new PassengerTracker(player, entityContext, vehicle);
        this.entity = new EntityTracker(
                player.entities(),
                player.transactions(),
                entityContext,
                passengers,
                player.playerInfos(),
                player.teams());
        this.entityMove = new EntityMoveTracker(player.entities(), player.steering(), entityContext);
        this.entityData = new EntityDataTracker(player, entityContext);
        this.vehicleUpdate = new VehicleUpdateTracker(player);
        this.fishingHook = new FishingHookTracker(player, velocity, vehicleUpdate);
        this.weather = new WeatherTracker(
                player.weather(), player.level(), player.user().protocol());
        this.spinAttack = new SpinAttackTracker(player);
        this.attackStrength = new AttackStrengthTracker(player);
        this.fireworkRocket = new FireworkRocketTracker(player, player.fireworkRockets());
        this.ravager = new RavagerTracker(player);
        this.mount = new MountTracker(player);
        this.mods = new ModTracker(player, services.rookProtocol(), services.config(), services.violationListener());
        this.simulation = new TickBuilder(player);
    }

    static Trackers of(RookPlayer player, SectionStore sections, PlayerServices services) {
        Trackers trackers = new Trackers(player, sections, services);
        player.level().listen(player.ticks().rate());
        player.level().listen(trackers.world);
        player.level().listen(trackers.border);
        player.level().listen(trackers.vehicle);
        player.level().listen(trackers.entity);
        player.level().listen(trackers.fishingHook);
        player.level().listen(trackers.weather);
        player.level().listen(trackers.fireworkRocket);
        player.level().listen(trackers.crystal);
        player.world().listen(player.entities());
        return trackers;
    }
}
