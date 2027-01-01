/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.registry;

import ac.rook.core.check.impl.block.breaking.aim.BreakBorder;
import ac.rook.core.check.impl.block.breaking.aim.BreakRaycast;
import ac.rook.core.check.impl.block.breaking.aim.BreakReach;
import ac.rook.core.check.impl.block.breaking.hands.BreakAttack;
import ac.rook.core.check.impl.block.breaking.hands.BreakSwing;
import ac.rook.core.check.impl.block.breaking.hands.BreakUse;
import ac.rook.core.check.impl.block.breaking.order.BreakAbort;
import ac.rook.core.check.impl.block.breaking.order.BreakItem;
import ac.rook.core.check.impl.block.breaking.order.BreakLimit;
import ac.rook.core.check.impl.block.breaking.order.BreakMode;
import ac.rook.core.check.impl.block.breaking.order.BreakOrder;
import ac.rook.core.check.impl.block.breaking.order.BreakRepeat;
import ac.rook.core.check.impl.block.fastbreak.FastBreakDelay;
import ac.rook.core.check.impl.block.fastbreak.FastBreakSpeed;
import ac.rook.core.check.impl.block.fastbreak.FastBreakTool;
import ac.rook.core.check.impl.block.place.PlaceBorder;
import ac.rook.core.check.impl.block.place.PlacePoint;
import ac.rook.core.check.impl.block.place.PlaceRaycast;
import ac.rook.core.check.impl.block.place.PlaceReach;
import ac.rook.core.check.impl.combat.AttackCharge;
import ac.rook.core.check.impl.combat.AttackStab;
import ac.rook.core.check.impl.combat.HitRaycast;
import ac.rook.core.check.impl.combat.HitReach;
import ac.rook.core.check.impl.connection.Backtrack;
import ac.rook.core.check.impl.connection.FakeLag;
import ac.rook.core.check.impl.inventory.click.ClickCreative;
import ac.rook.core.check.impl.inventory.click.ClickSlot;
import ac.rook.core.check.impl.inventory.click.ClickType;
import ac.rook.core.check.impl.inventory.item.ItemBusy;
import ac.rook.core.check.impl.inventory.item.ItemHand;
import ac.rook.core.check.impl.inventory.item.ItemMissing;
import ac.rook.core.check.impl.inventory.item.ItemRelease;
import ac.rook.core.check.impl.inventory.menu.MenuBook;
import ac.rook.core.check.impl.inventory.menu.MenuBundle;
import ac.rook.core.check.impl.inventory.menu.MenuButton;
import ac.rook.core.check.impl.inventory.menu.MenuClosed;
import ac.rook.core.check.impl.inventory.menu.MenuOperator;
import ac.rook.core.check.impl.inventory.menu.MenuSign;
import ac.rook.core.check.impl.inventory.open.hands.InventoryAttack;
import ac.rook.core.check.impl.inventory.open.hands.InventoryBreak;
import ac.rook.core.check.impl.inventory.open.hands.InventoryInteract;
import ac.rook.core.check.impl.inventory.open.hands.InventorySwing;
import ac.rook.core.check.impl.inventory.open.hands.InventoryUse;
import ac.rook.core.check.impl.inventory.open.movement.InventoryEarly;
import ac.rook.core.check.impl.inventory.open.movement.InventoryGlide;
import ac.rook.core.check.impl.inventory.open.movement.InventoryJump;
import ac.rook.core.check.impl.inventory.open.movement.InventoryMove;
import ac.rook.core.check.impl.inventory.open.movement.InventoryRotate;
import ac.rook.core.check.impl.inventory.open.screen.InventoryClosed;
import ac.rook.core.check.impl.inventory.open.screen.InventoryMount;
import ac.rook.core.check.impl.inventory.open.screen.InventoryOrder;
import ac.rook.core.check.impl.inventory.open.screen.InventoryReopen;
import ac.rook.core.check.impl.inventory.open.screen.InventoryTick;
import ac.rook.core.check.impl.inventory.open.slot.InventoryDrop;
import ac.rook.core.check.impl.inventory.open.slot.InventoryPick;
import ac.rook.core.check.impl.inventory.open.slot.InventorySlot;
import ac.rook.core.check.impl.inventory.open.slot.InventorySwap;
import ac.rook.core.check.impl.movement.GroundSpoof;
import ac.rook.core.check.impl.movement.Simulation;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleJump;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleLimit;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleMissing;
import ac.rook.core.check.impl.movement.vehicle.motion.VehiclePaddle;
import ac.rook.core.check.impl.movement.vehicle.motion.VehiclePosition;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleResponse;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleRotation;
import ac.rook.core.check.impl.movement.vehicle.motion.VehicleRowing;
import ac.rook.core.check.impl.movement.vehicle.steering.VehicleHarness;
import ac.rook.core.check.impl.movement.vehicle.steering.VehicleRider;
import ac.rook.core.check.impl.movement.vehicle.steering.VehicleRod;
import ac.rook.core.check.impl.movement.vehicle.steering.VehicleSaddle;
import ac.rook.core.check.impl.movement.vehicle.steering.VehicleStill;
import ac.rook.core.check.impl.packet.client.CommandEntity;
import ac.rook.core.check.impl.packet.client.CommandRespawn;
import ac.rook.core.check.impl.packet.client.CommandSneak;
import ac.rook.core.check.impl.packet.client.CommandWake;
import ac.rook.core.check.impl.packet.client.Mod;
import ac.rook.core.check.impl.packet.client.SettingsChat;
import ac.rook.core.check.impl.packet.client.SpectatorTeleport;
import ac.rook.core.check.impl.packet.connection.ChunkBatch;
import ac.rook.core.check.impl.packet.connection.KeepAliveLate;
import ac.rook.core.check.impl.packet.connection.PongBundle;
import ac.rook.core.check.impl.packet.connection.PongTick;
import ac.rook.core.check.impl.packet.hands.action.ActionBlock;
import ac.rook.core.check.impl.packet.hands.action.ActionHand;
import ac.rook.core.check.impl.packet.hands.action.ActionOrder;
import ac.rook.core.check.impl.packet.hands.action.ActionUse;
import ac.rook.core.check.impl.packet.hands.action.Loaded;
import ac.rook.core.check.impl.packet.hands.action.Sequence;
import ac.rook.core.check.impl.packet.hands.interact.InteractBorder;
import ac.rook.core.check.impl.packet.hands.interact.InteractOrder;
import ac.rook.core.check.impl.packet.hands.interact.InteractPoint;
import ac.rook.core.check.impl.packet.hands.interact.InteractSneak;
import ac.rook.core.check.impl.packet.hands.slot.SlotAttack;
import ac.rook.core.check.impl.packet.hands.slot.SlotBreak;
import ac.rook.core.check.impl.packet.hands.slot.SlotLimit;
import ac.rook.core.check.impl.packet.hands.slot.SlotRange;
import ac.rook.core.check.impl.packet.hands.slot.SlotRepeat;
import ac.rook.core.check.impl.packet.hands.slot.SlotUse;
import ac.rook.core.check.impl.packet.hands.swing.SwingAlone;
import ac.rook.core.check.impl.packet.hands.swing.SwingAttack;
import ac.rook.core.check.impl.packet.hands.swing.SwingClick;
import ac.rook.core.check.impl.packet.hands.swing.SwingMissed;
import ac.rook.core.check.impl.packet.hands.swing.SwingUse;
import ac.rook.core.check.impl.packet.hands.target.block.TargetBlock;
import ac.rook.core.check.impl.packet.hands.target.block.TargetFace;
import ac.rook.core.check.impl.packet.hands.target.block.TargetPoint;
import ac.rook.core.check.impl.packet.hands.target.block.TargetPosition;
import ac.rook.core.check.impl.packet.hands.target.entity.TargetEntity;
import ac.rook.core.check.impl.packet.hands.target.entity.TargetMissing;
import ac.rook.core.check.impl.packet.hands.target.entity.TargetMixed;
import ac.rook.core.check.impl.packet.hands.target.entity.TargetSelf;
import ac.rook.core.check.impl.packet.hands.target.entity.TargetType;
import ac.rook.core.check.impl.packet.movement.flying.FlyingAbility;
import ac.rook.core.check.impl.packet.movement.flying.FlyingRepeat;
import ac.rook.core.check.impl.packet.movement.flying.GlideStart;
import ac.rook.core.check.impl.packet.movement.input.InputLimit;
import ac.rook.core.check.impl.packet.movement.input.InputRepeat;
import ac.rook.core.check.impl.packet.movement.move.MoveLimit;
import ac.rook.core.check.impl.packet.movement.move.MoveReminder;
import ac.rook.core.check.impl.packet.movement.move.MoveRepeat;
import ac.rook.core.check.impl.packet.movement.move.MoveSmall;
import ac.rook.core.check.impl.packet.movement.rotation.RotationBoat;
import ac.rook.core.check.impl.packet.movement.rotation.RotationIgnored;
import ac.rook.core.check.impl.packet.movement.rotation.RotationPitch;
import ac.rook.core.check.impl.packet.movement.rotation.RotationRepeat;
import ac.rook.core.check.impl.packet.movement.rotation.RotationUse;
import ac.rook.core.check.impl.packet.movement.sprint.SprintKey;
import ac.rook.core.check.impl.packet.movement.sprint.SprintLimit;
import ac.rook.core.check.impl.packet.movement.sprint.SprintRepeat;
import ac.rook.core.check.impl.packet.movement.sprint.SprintStart;
import ac.rook.core.check.impl.packet.movement.sprint.SprintStop;
import ac.rook.core.check.impl.packet.movement.teleport.TeleportPosition;
import ac.rook.core.check.impl.packet.movement.teleport.TeleportRotation;
import ac.rook.core.check.impl.packet.movement.teleport.TeleportTick;
import ac.rook.core.check.impl.packet.post.PostAttack;
import ac.rook.core.check.impl.packet.post.PostBreak;
import ac.rook.core.check.impl.packet.post.PostInput;
import ac.rook.core.check.impl.packet.post.PostInventory;
import ac.rook.core.check.impl.packet.post.PostSlot;
import ac.rook.core.check.impl.packet.post.PostSwing;
import ac.rook.core.check.impl.packet.post.PostUse;
import ac.rook.core.check.impl.timer.TimerFast;
import ac.rook.core.check.impl.timer.TimerSlow;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.player.action.attack.hit.HitKind;
import lombok.Getter;

import java.util.List;

@Getter
public final class CheckRegistry {

    private final List<RegisteredCheck> checks;
    private final CheckNames names;
    private final PacketChecks packetChecks;

    public CheckRegistry(List<RegisteredCheck> checks) {
        this.checks = List.copyOf(checks);
        this.names = new CheckNames(this.checks);
        this.packetChecks = new PacketChecks(this.checks);
    }

    public static CheckRegistry standard() {
        return new CheckRegistry(List.of(
                new RegisteredCheck(TimerFast.INFO, TimerFast::new),
                new RegisteredCheck(TimerSlow.INFO, TimerSlow::new),
                new RegisteredCheck(Mod.INFO, Mod::new),
                new RegisteredCheck(Backtrack.INFO, Backtrack::new),
                new RegisteredCheck(FakeLag.INFO, FakeLag::new),
                new RegisteredCheck(HitReach.ATTACK, () -> new HitReach(HitKind.ATTACK)),
                new RegisteredCheck(HitRaycast.ATTACK, () -> new HitRaycast(HitKind.ATTACK)),
                new RegisteredCheck(HitReach.INTERACT, () -> new HitReach(HitKind.INTERACT)),
                new RegisteredCheck(HitRaycast.INTERACT, () -> new HitRaycast(HitKind.INTERACT)),
                new RegisteredCheck(InventoryAttack.INFO, InventoryAttack::new),
                new RegisteredCheck(InventoryInteract.INFO, InventoryInteract::new),
                new RegisteredCheck(InventoryUse.INFO, InventoryUse::new),
                new RegisteredCheck(InventoryBreak.INFO, InventoryBreak::new),
                new RegisteredCheck(InventoryDrop.INFO, InventoryDrop::new),
                new RegisteredCheck(InventorySwap.INFO, InventorySwap::new),
                new RegisteredCheck(InventorySlot.INFO, InventorySlot::new),
                new RegisteredCheck(InventoryMove.INFO, InventoryMove::new),
                new RegisteredCheck(InventoryEarly.INFO, InventoryEarly::new),
                new RegisteredCheck(InventoryJump.INFO, InventoryJump::new),
                new RegisteredCheck(InventoryPick.INFO, InventoryPick::new),
                new RegisteredCheck(InventoryGlide.INFO, InventoryGlide::new),
                new RegisteredCheck(ClickSlot.INFO, ClickSlot::new),
                new RegisteredCheck(ClickType.INFO, ClickType::new),
                new RegisteredCheck(ClickCreative.INFO, ClickCreative::new),
                new RegisteredCheck(InventoryReopen.INFO, InventoryReopen::new),
                new RegisteredCheck(InventoryMount.INFO, InventoryMount::new),
                new RegisteredCheck(InventorySwing.INFO, InventorySwing::new),
                new RegisteredCheck(MenuClosed.INFO, MenuClosed::new),
                new RegisteredCheck(MenuButton.INFO, MenuButton::new),
                new RegisteredCheck(MenuBundle.INFO, MenuBundle::new),
                new RegisteredCheck(MenuSign.INFO, MenuSign::new),
                new RegisteredCheck(MenuBook.INFO, MenuBook::new),
                new RegisteredCheck(MenuOperator.INFO, MenuOperator::new),
                new RegisteredCheck(ItemMissing.INFO, ItemMissing::new),
                new RegisteredCheck(ItemBusy.INFO, ItemBusy::new),
                new RegisteredCheck(ItemRelease.INFO, ItemRelease::new),
                new RegisteredCheck(ItemHand.INFO, ItemHand::new),
                new RegisteredCheck(FastBreakSpeed.INFO, FastBreakSpeed::new),
                new RegisteredCheck(FastBreakDelay.INFO, FastBreakDelay::new),
                new RegisteredCheck(FastBreakTool.INFO, FastBreakTool::new),
                new RegisteredCheck(BreakReach.INFO, BreakReach::new),
                new RegisteredCheck(BreakRaycast.INFO, BreakRaycast::new),
                new RegisteredCheck(BreakSwing.INFO, BreakSwing::new),
                new RegisteredCheck(BreakUse.INFO, BreakUse::new),
                new RegisteredCheck(BreakAttack.INFO, BreakAttack::new),
                new RegisteredCheck(BreakLimit.INFO, BreakLimit::new),
                new RegisteredCheck(BreakRepeat.INFO, BreakRepeat::new),
                new RegisteredCheck(BreakMode.INFO, BreakMode::new),
                new RegisteredCheck(BreakItem.INFO, BreakItem::new),
                new RegisteredCheck(BreakBorder.INFO, BreakBorder::new),
                new RegisteredCheck(BreakOrder.INFO, BreakOrder::new),
                new RegisteredCheck(BreakAbort.INFO, BreakAbort::new),
                new RegisteredCheck(PlaceReach.INFO, PlaceReach::new),
                new RegisteredCheck(PlaceRaycast.INFO, PlaceRaycast::new),
                new RegisteredCheck(PlacePoint.INFO, PlacePoint::new),
                new RegisteredCheck(PlaceBorder.INFO, PlaceBorder::new),
                new RegisteredCheck(Simulation.TYPES, Simulation::new),
                new RegisteredCheck(GroundSpoof.INFO, GroundSpoof::new),
                new RegisteredCheck(VehicleSaddle.INFO, VehicleSaddle::new),
                new RegisteredCheck(VehicleRod.INFO, VehicleRod::new),
                new RegisteredCheck(VehicleHarness.INFO, VehicleHarness::new),
                new RegisteredCheck(VehicleStill.INFO, VehicleStill::new),
                new RegisteredCheck(VehicleRider.INFO, VehicleRider::new),
                new RegisteredCheck(VehiclePosition.INFO, VehiclePosition::new),
                new RegisteredCheck(VehicleRowing.INFO, VehicleRowing::new),
                new RegisteredCheck(VehicleJump.INFO, VehicleJump::new),
                new RegisteredCheck(VehiclePaddle.INFO, VehiclePaddle::new),
                new RegisteredCheck(VehicleLimit.INFO, VehicleLimit::new),
                new RegisteredCheck(VehicleResponse.INFO, VehicleResponse::new),
                new RegisteredCheck(VehicleMissing.INFO, VehicleMissing::new),
                new RegisteredCheck(VehicleRotation.INFO, VehicleRotation::new),
                new RegisteredCheck(SlotAttack.INFO, SlotAttack::new),
                new RegisteredCheck(SlotUse.INFO, SlotUse::new),
                new RegisteredCheck(SlotBreak.INFO, SlotBreak::new),
                new RegisteredCheck(SlotRepeat.INFO, SlotRepeat::new),
                new RegisteredCheck(SlotLimit.INFO, SlotLimit::new),
                new RegisteredCheck(InteractSneak.INFO, InteractSneak::new),
                new RegisteredCheck(MoveRepeat.INFO, MoveRepeat::new),
                new RegisteredCheck(CommandEntity.INFO, CommandEntity::new),
                new RegisteredCheck(CommandSneak.INFO, CommandSneak::new),
                new RegisteredCheck(CommandWake.INFO, CommandWake::new),
                new RegisteredCheck(CommandRespawn.INFO, CommandRespawn::new),
                new RegisteredCheck(SettingsChat.INFO, SettingsChat::new),
                new RegisteredCheck(ChunkBatch.INFO, ChunkBatch::new),
                new RegisteredCheck(SlotRange.INFO, SlotRange::new),
                new RegisteredCheck(KeepAliveLate.INFO, KeepAliveLate::new),
                new RegisteredCheck(InventoryOrder.INFO, InventoryOrder::new),
                new RegisteredCheck(PostAttack.INFO, PostAttack::new),
                new RegisteredCheck(PostUse.INFO, PostUse::new),
                new RegisteredCheck(PostBreak.INFO, PostBreak::new),
                new RegisteredCheck(PostSwing.INFO, PostSwing::new),
                new RegisteredCheck(PostSlot.INFO, PostSlot::new),
                new RegisteredCheck(PostInventory.INFO, PostInventory::new),
                new RegisteredCheck(PostInput.INFO, PostInput::new),
                new RegisteredCheck(PongTick.INFO, PongTick::new),
                new RegisteredCheck(PongBundle.INFO, PongBundle::new),
                new RegisteredCheck(TeleportTick.INFO, TeleportTick::new),
                new RegisteredCheck(TeleportPosition.INFO, TeleportPosition::new),
                new RegisteredCheck(TeleportRotation.INFO, TeleportRotation::new),
                new RegisteredCheck(InventoryTick.INFO, InventoryTick::new),
                new RegisteredCheck(InventoryClosed.INFO, InventoryClosed::new),
                new RegisteredCheck(SprintRepeat.INFO, SprintRepeat::new),
                new RegisteredCheck(SprintLimit.INFO, SprintLimit::new),
                new RegisteredCheck(SprintStart.INFO, SprintStart::new),
                new RegisteredCheck(SprintKey.INFO, SprintKey::new),
                new RegisteredCheck(SprintStop.INFO, SprintStop::new),
                new RegisteredCheck(GlideStart.INFO, GlideStart::new),
                new RegisteredCheck(SpectatorTeleport.INFO, SpectatorTeleport::new),
                new RegisteredCheck(InputRepeat.INFO, InputRepeat::new),
                new RegisteredCheck(InputLimit.INFO, InputLimit::new),
                new RegisteredCheck(FlyingRepeat.INFO, FlyingRepeat::new),
                new RegisteredCheck(MoveLimit.INFO, MoveLimit::new),
                new RegisteredCheck(MoveSmall.INFO, MoveSmall::new),
                new RegisteredCheck(MoveReminder.INFO, MoveReminder::new),
                new RegisteredCheck(AttackCharge.INFO, AttackCharge::new),
                new RegisteredCheck(AttackStab.INFO, AttackStab::new),
                new RegisteredCheck(SwingAttack.INFO, SwingAttack::new),
                new RegisteredCheck(SwingUse.INFO, SwingUse::new),
                new RegisteredCheck(SwingClick.INFO, SwingClick::new),
                new RegisteredCheck(SwingMissed.INFO, SwingMissed::new),
                new RegisteredCheck(SwingAlone.INFO, SwingAlone::new),
                new RegisteredCheck(InteractOrder.INFO, InteractOrder::new),
                new RegisteredCheck(InteractPoint.INFO, InteractPoint::new),
                new RegisteredCheck(InteractBorder.INFO, InteractBorder::new),
                new RegisteredCheck(Sequence.INFO, Sequence::new),
                new RegisteredCheck(Loaded.INFO, Loaded::new),
                new RegisteredCheck(TargetEntity.INFO, TargetEntity::new),
                new RegisteredCheck(TargetSelf.INFO, TargetSelf::new),
                new RegisteredCheck(TargetMissing.INFO, TargetMissing::new),
                new RegisteredCheck(TargetType.INFO, TargetType::new),
                new RegisteredCheck(TargetFace.INFO, TargetFace::new),
                new RegisteredCheck(TargetPoint.INFO, TargetPoint::new),
                new RegisteredCheck(TargetPosition.INFO, TargetPosition::new),
                new RegisteredCheck(TargetBlock.INFO, TargetBlock::new),
                new RegisteredCheck(TargetMixed.INFO, TargetMixed::new),
                new RegisteredCheck(ActionOrder.INFO, ActionOrder::new),
                new RegisteredCheck(ActionHand.INFO, ActionHand::new),
                new RegisteredCheck(ActionUse.INFO, ActionUse::new),
                new RegisteredCheck(ActionBlock.INFO, ActionBlock::new),
                new RegisteredCheck(FlyingAbility.INFO, FlyingAbility::new),
                new RegisteredCheck(RotationPitch.INFO, RotationPitch::new),
                new RegisteredCheck(RotationBoat.INFO, RotationBoat::new),
                new RegisteredCheck(RotationRepeat.INFO, RotationRepeat::new),
                new RegisteredCheck(RotationUse.INFO, RotationUse::new),
                new RegisteredCheck(RotationIgnored.INFO, RotationIgnored::new),
                new RegisteredCheck(InventoryRotate.INFO, InventoryRotate::new)));
    }

    public List<CheckInfo> infos() {
        return names.infos();
    }

    public CheckInfo info(int index) {
        return names.info(index);
    }
}
