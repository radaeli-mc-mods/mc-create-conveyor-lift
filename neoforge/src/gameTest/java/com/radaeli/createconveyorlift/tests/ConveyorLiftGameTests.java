package com.radaeli.createconveyorlift.tests;

import com.mojang.authlib.GameProfile;
import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftBlock;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftBlockEntity;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftInventory;
import com.radaeli.createconveyorlift.neoforge.EnclosedConveyorLiftBlock;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftItem;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftRegistry;
import com.radaeli.createconveyorlift.neoforge.LiftBlockProperties;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(CreateConveyorLiftCommon.MOD_ID)
public final class ConveyorLiftGameTests {
    private static final String TEMPLATE = CreateConveyorLiftCommon.MOD_ID + ":empty";

    private ConveyorLiftGameTests() {
    }

    @GameTestGenerator
    public static List<TestFunction> generate() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("placement_two_click_and_single_item_cost", 40, ConveyorLiftGameTests::placementTwoClick));
        tests.add(test("placement_turned_ports", 40, ConveyorLiftGameTests::turnPortsWhilePlacing));
        tests.add(test("wrench_rotate_ports_and_tracks", 40, ConveyorLiftGameTests::wrenchRotatePortsAndTracks));
        tests.add(test("casing_apply_swap_and_remove", 40, ConveyorLiftGameTests::casingApplySwapRemove));
        tests.add(test("kinetics_power_bottom_and_top_rotated", 60, ConveyorLiftGameTests::kineticsRotatedPorts));
        tests.add(test("vertical_transport_up_and_reverse_down", 240, ConveyorLiftGameTests::verticalTransportUpAndDown));
        tests.add(test("direct_belt_to_lift_to_belt_and_backpressure", 260, ConveyorLiftGameTests::beltToLiftToBeltAndBackpressure));
        tests.add(test("package_transport_and_entity_ejection", 200, ConveyorLiftGameTests::packageTransportAndEjection));
        tests.add(test("sneak_wrench_dismantle_refunds", 60, ConveyorLiftGameTests::sneakWrenchDismantle));
        tests.add(test("funnel_chest_and_manual_interactions", 180, ConveyorLiftGameTests::funnelChestAndManual));
        tests.add(test("survival_break_refunds_single_lift", 60, ConveyorLiftGameTests::survivalBreakRefunds));
        tests.add(test("enclosed_lift_window_and_refund", 40, ConveyorLiftGameTests::enclosedLift));
        tests.add(test("cargo_rides_trays_and_stops_with_them", 200, ConveyorLiftGameTests::cargoRidesTrays));
        tests.add(test("curtains_and_full_belt_throughput", 240, ConveyorLiftGameTests::curtainsAndThroughput));
        tests.add(test("trays_meet_the_items_of_a_belt", 420, ConveyorLiftGameTests::traysMeetTheBelt));
        return tests;
    }

    private static TestFunction test(String name, int maxTicks, Consumer<GameTestHelper> action) {
        return new TestFunction(
                "conveyor_lift",
                CreateConveyorLiftCommon.MOD_ID + "." + name,
                TEMPLATE,
                maxTicks,
                0,
                true,
                action
        );
    }

    private static void placementTwoClick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        ItemStack stack = new ItemStack(ConveyorLiftRegistry.CONVEYOR_LIFT_ITEM.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        BlockPos floorPos = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(floorPos, Blocks.STONE.defaultBlockState());
        BlockPos topAnchorSupport = helper.absolutePos(new BlockPos(4, 6, 3));
        level.setBlockAndUpdate(topAnchorSupport, Blocks.STONE.defaultBlockState());

        // 1st click on top face of floor -> startPos = (4, 2, 4)
        useItem(level, player, stack, floorPos, Direction.UP);
        assertTrue(helper, ConveyorLiftItem.hasPendingStart(stack), "Expected pending start anchor after 1st click");

        // 2nd click on south face of (4, 6, 3) -> endPos = (4, 6, 4), height = 5
        useItem(level, player, stack, topAnchorSupport, Direction.SOUTH);
        assertTrue(helper, !ConveyorLiftItem.hasPendingStart(stack), "Pending start anchor should clear after 2nd click");
        assertTrue(helper, stack.getCount() == 1, "Expected 1 conveyor_lift consumed (same cost as Belt), remaining=" + stack.getCount());

        BlockPos bottomPos = helper.absolutePos(new BlockPos(4, 2, 4));
        for (int i = 0; i < 5; i++) {
            BlockState state = level.getBlockState(bottomPos.above(i));
            assertTrue(helper, state.is(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get()), "Missing lift segment at index " + i);
            assertTrue(helper, state.getValue(ConveyorLiftBlock.TRACK) == level.getBlockState(bottomPos).getValue(ConveyorLiftBlock.FACING), "Tracks must follow the bottom at index " + i);
            LiftBlockProperties.Part expectedPart = i == 0 ? LiftBlockProperties.Part.BOTTOM
                    : (i == 4 ? LiftBlockProperties.Part.TOP : LiftBlockProperties.Part.MIDDLE);
            assertTrue(helper, state.getValue(LiftBlockProperties.PART) == expectedPart, "Wrong part at index " + i);
            ConveyorLiftBlockEntity be = (ConveyorLiftBlockEntity) level.getBlockEntity(bottomPos.above(i));
            assertTrue(helper, be != null && be.getControllerPos().equals(bottomPos) && be.getLiftHeight() == 5, "Controller link broken at " + i);
        }
        helper.succeed();
    }

    private static void turnPortsWhilePlacing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        ItemStack stack = new ItemStack(ConveyorLiftRegistry.CONVEYOR_LIFT_ITEM.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos support = helper.absolutePos(new BlockPos(4, 6, 3));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());

        ConveyorLiftItem.turnPort(player, true, Direction.EAST);
        assertTrue(helper, !ConveyorLiftItem.hasPendingStart(stack), "Turning must not start a placement");

        // Start at the top, so the second end is the bottom one.
        useItem(level, player, stack, support, Direction.SOUTH);
        Direction unturned = ConveyorLiftItem.getPendingStartFacing(stack);
        ConveyorLiftItem.turnPort(player, true, unturned.getClockWise());
        ConveyorLiftItem.turnPort(player, false, unturned.getCounterClockWise());
        ConveyorLiftItem.turnPort(player, false, Direction.UP);
        BlockPos floor = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        useItem(level, player, stack, floor, Direction.UP);
        BlockState top = level.getBlockState(helper.absolutePos(new BlockPos(4, 6, 4)));
        BlockState bottom = level.getBlockState(helper.absolutePos(new BlockPos(4, 2, 4)));
        assertTrue(helper, top.is(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get()) && bottom.is(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get()), "Lift was not placed");
        assertTrue(helper, top.getValue(ConveyorLiftBlock.FACING) == unturned.getClockWise(), "Top must face where the player turned it");
        assertTrue(helper, bottom.getValue(ConveyorLiftBlock.FACING) == unturned.getCounterClockWise(), "Bottom must face where the player turned it");
        assertTrue(helper, top.getValue(ConveyorLiftBlock.TRACK) == unturned.getCounterClockWise(), "Tracks must follow the turned bottom");

        // The next lift of the stack starts without the turns of this one.
        BlockPos otherFloor = helper.absolutePos(new BlockPos(6, 1, 6));
        level.setBlockAndUpdate(otherFloor, Blocks.STONE.defaultBlockState());
        useItem(level, player, stack, otherFloor, Direction.UP);
        assertTrue(helper, ConveyorLiftItem.getPendingStartFacing(stack) == unturned
                && ConveyorLiftItem.getEndFacing(stack, level, otherFloor, Direction.UP, player) == unturned, "Turns must not carry over");
        helper.succeed();
    }

    private static void wrenchRotatePortsAndTracks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 4, Direction.NORTH, Direction.NORTH);

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        // Wrench TOP -> NORTH -> EAST -> SOUTH while BOTTOM stays NORTH
        BlockPos top = bottom.above(3);
        wrenchBlock(level, player, wrench, top, false);
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock.FACING) == Direction.EAST, "TOP should rotate to EAST");
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock.FACING) == Direction.NORTH, "BOTTOM should stay NORTH");

        wrenchBlock(level, player, wrench, top, false);
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock.FACING) == Direction.SOUTH, "TOP should rotate to SOUTH");

        // Wrench MIDDLE -> nothing to toggle on an open lift
        BlockPos mid1 = bottom.above(1);
        BlockPos mid2 = bottom.above(2);
        BlockState openMiddle = level.getBlockState(mid1);
        wrenchBlock(level, player, wrench, mid1, false);
        assertTrue(helper, level.getBlockState(mid1) == openMiddle, "An open middle segment has nothing to toggle");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock.TRACK) == Direction.NORTH, "Turning the top mouth must not turn the tracks");

        // Wrench BOTTOM -> NORTH -> EAST, turning the tracks of the whole lift
        wrenchBlock(level, player, wrench, bottom, false);
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock.FACING) == Direction.EAST, "BOTTOM should rotate to EAST");
        assertTrue(helper, level.getBlockState(mid1).getValue(ConveyorLiftBlock.FACING) == Direction.EAST, "MIDDLE should sync facing to EAST");
        assertTrue(helper, level.getBlockState(mid2).getValue(ConveyorLiftBlock.TRACK) == Direction.EAST, "Tracks should follow the bottom");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock.TRACK) == Direction.EAST, "Tracks inside the top should follow the bottom");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock.FACING) == Direction.SOUTH, "The top mouth should stay SOUTH");
        helper.succeed();
    }

    private static void casingApplySwapRemove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 3, Direction.NORTH, Direction.SOUTH);
        BlockPos mid = bottom.above(1);

        // Apply Andesite Casing
        ItemStack andesite = new ItemStack(AllBlocks.ANDESITE_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, andesite);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties.CASING) == LiftBlockProperties.Casing.ANDESITE, "Expected ANDESITE casing");
        assertTrue(helper, andesite.isEmpty(), "Andesite casing should be consumed");

        // Swap to Brass Casing (refunds Andesite Casing)
        ItemStack brass = new ItemStack(AllBlocks.BRASS_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, brass);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties.CASING) == LiftBlockProperties.Casing.BRASS, "Expected BRASS casing");
        assertTrue(helper, countItem(player, AllBlocks.ANDESITE_CASING.get().asItem()) == 1, "Old Andesite casing should be refunded");

        // Click again with Brass Casing -> removes casing and refunds Brass
        ItemStack brass2 = new ItemStack(AllBlocks.BRASS_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, brass2);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties.CASING) == LiftBlockProperties.Casing.NONE, "Expected NONE casing");
        assertTrue(helper, countItem(player, AllBlocks.BRASS_CASING.get().asItem()) >= 1, "Brass casing should be refunded");
        helper.succeed();
    }

    private static void kineticsRotatedPorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Lift A: bottom NORTH, top EAST (90 deg), powered from BOTTOM (motor facing WEST inverts RPM -> -64 moves UP)
        BlockPos bottomA = helper.absolutePos(new BlockPos(4, 1, 4));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottomA, 4, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottomA.east(), Direction.WEST, -64);

        // Lift B: bottom NORTH, top SOUTH (180 deg), powered from TOP (motor WEST * -1 mod -> +64 moves UP)
        BlockPos bottomB = helper.absolutePos(new BlockPos(8, 1, 4));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottomB, 4, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, bottomB.above(3).east(), Direction.WEST, 64);

        helper.runAfterDelay(15, () -> {
            ConveyorLiftBlockEntity ctrlA = (ConveyorLiftBlockEntity) level.getBlockEntity(bottomA);
            ConveyorLiftBlockEntity topA = (ConveyorLiftBlockEntity) level.getBlockEntity(bottomA.above(3));
            assertTrue(helper, ctrlA != null && Math.abs(ctrlA.getSpeed()) == 64.0f, "Lift A bottom speed expected 64, got " + (ctrlA == null ? "null" : ctrlA.getSpeed()));
            assertTrue(helper, topA != null && Math.abs(topA.getSpeed()) == 64.0f, "Lift A top speed expected 64, got " + (topA == null ? "null" : topA.getSpeed()));
            assertTrue(helper, ctrlA.isMovingUp(), "Lift A should move UP");

            ConveyorLiftBlockEntity ctrlB = (ConveyorLiftBlockEntity) level.getBlockEntity(bottomB);
            ConveyorLiftBlockEntity topB = (ConveyorLiftBlockEntity) level.getBlockEntity(bottomB.above(3));
            assertTrue(helper, topB != null && Math.abs(topB.getSpeed()) == 64.0f, "Lift B top speed expected 64");
            assertTrue(helper, ctrlB != null && Math.abs(ctrlB.getSpeed()) == 64.0f, "Lift B bottom speed expected 64 when powered from TOP (180 deg)");
            assertTrue(helper, ctrlB.isMovingUp(), "Lift B should move UP when powered from 180-deg rotated TOP");
            helper.succeed();
        });
    }

    private static void verticalTransportUpAndDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(3);
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 4, Direction.NORTH, Direction.EAST);

        // Top exit Depot at top.east()
        BlockPos topDepotPos = top.east();
        level.setBlockAndUpdate(topDepotPos, AllBlocks.DEPOT.getDefaultState());
        // Bottom exit Depot at bottom.north()
        BlockPos bottomDepotPos = bottom.north();
        level.setBlockAndUpdate(bottomDepotPos, AllBlocks.DEPOT.getDefaultState());

        // Power UP: motor facing WEST with -128 gives shaft +128, matching the incoming belt
        BlockPos motorPos = bottom.east();
        placeMotor(level, motorPos, Direction.WEST, -128);

        helper.runAfterDelay(10, () -> {
            DirectBeltInputBehaviour bottomInput = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, bottomInput != null && bottomInput.canInsertFromSide(Direction.SOUTH), "Bottom input should accept from SOUTH (into NORTH mouth)");
            ItemStack rem = bottomInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.DIAMOND, 3)), Direction.SOUTH, false);
            assertTrue(helper, rem.isEmpty(), "Bottom input should accept diamonds");
        });

        // Wait for upward arrival, then reverse motor and transport emerald DOWN
        helper.runAfterDelay(90, () -> {
            DepotBlockEntity topDepot = (DepotBlockEntity) level.getBlockEntity(topDepotPos);
            assertTrue(helper, topDepot != null && topDepot.getHeldItem().is(Items.DIAMOND) && topDepot.getHeldItem().getCount() == 3,
                    "Expected 3 diamonds on top Depot, got " + (topDepot == null ? "null" : topDepot.getHeldItem()));

            // Clear top depot and reverse motor to +128 (moves DOWN)
            topDepot.setHeldItem(ItemStack.EMPTY);
            CreativeMotorBlockEntity motor = (CreativeMotorBlockEntity) level.getBlockEntity(motorPos);
            assertTrue(helper, motor != null, "Motor missing");
            motor.generatedSpeed.setValue(128);
            motor.updateGeneratedRotation();
        });

        helper.runAfterDelay(105, () -> {
            DirectBeltInputBehaviour topInput = BlockEntityBehaviour.get(level, top, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, topInput != null && topInput.canInsertFromSide(Direction.WEST), "Top input should accept from WEST (into EAST mouth) when moving DOWN");
            ItemStack rem = topInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.EMERALD, 2)), Direction.WEST, false);
            assertTrue(helper, rem.isEmpty(), "Top input should accept emeralds");
        });

        helper.runAfterDelay(210, () -> {
            DepotBlockEntity bottomDepot = (DepotBlockEntity) level.getBlockEntity(bottomDepotPos);
            assertTrue(helper, bottomDepot != null && bottomDepot.getHeldItem().is(Items.EMERALD) && bottomDepot.getHeldItem().getCount() == 2,
                    "Expected 2 emeralds on bottom Depot after reversal, got " + (bottomDepot == null ? "null" : bottomDepot.getHeldItem()));
            helper.succeed();
        });
    }

    private static void beltToLiftToBeltAndBackpressure(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Lift at (6, 1, 6) height 3, bottom facing NORTH, top facing EAST (90 deg turn!)
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        BlockPos top = bottom.above(2);
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -128);

        // Input horizontal Belt at (6, 1, 3) -> (6, 1, 5) moving SOUTH into bottom mouth
        BlockPos inBeltStart = helper.absolutePos(new BlockPos(6, 1, 3));
        BlockPos inBeltEnd = helper.absolutePos(new BlockPos(6, 1, 5));
        placeHorizontalBelt(level, inBeltStart, inBeltEnd, Direction.Axis.X);
        placeMotor(level, inBeltStart.east(), Direction.WEST, -128);

        // Output horizontal Belt at (7, 3, 6) -> (9, 3, 6) moving EAST away from top mouth
        BlockPos outBeltStart = helper.absolutePos(new BlockPos(7, 3, 6));
        BlockPos outBeltEnd = helper.absolutePos(new BlockPos(9, 3, 6));
        placeHorizontalBelt(level, outBeltStart, outBeltEnd, Direction.Axis.Z);
        placeMotor(level, outBeltStart.south(), Direction.NORTH, 128);
        // Catch Depot at end of output belt (10, 3, 6)
        BlockPos catchDepotPos = helper.absolutePos(new BlockPos(10, 3, 6));
        level.setBlockAndUpdate(catchDepotPos, AllBlocks.DEPOT.getDefaultState());

        // Separate Backpressure lift at (12, 1, 6) with solid stone wall blocking top exit
        BlockPos bpBottom = helper.absolutePos(new BlockPos(12, 1, 6));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bpBottom, 3, Direction.NORTH, Direction.NORTH);
        level.setBlockAndUpdate(bpBottom.above(2).north(), Blocks.STONE.defaultBlockState());
        placeMotor(level, bpBottom.east(), Direction.WEST, -128);

        helper.runAfterDelay(12, () -> {
            BeltBlockEntity inBeltBE = (BeltBlockEntity) level.getBlockEntity(inBeltStart);
            BeltBlockEntity outBeltBE = (BeltBlockEntity) level.getBlockEntity(outBeltStart);
            assertTrue(helper, inBeltBE != null && inBeltBE.getMovementFacing() == Direction.SOUTH,
                    "Input belt must move SOUTH, got " + (inBeltBE == null ? "null" : inBeltBE.getMovementFacing()));
            assertTrue(helper, outBeltBE != null && outBeltBE.getMovementFacing() == Direction.EAST,
                    "Output belt must move EAST, got " + (outBeltBE == null ? "null" : outBeltBE.getMovementFacing()));
            // Feed iron ingot onto input belt
            DirectBeltInputBehaviour inBelt = BlockEntityBehaviour.get(level, inBeltStart, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, inBelt != null, "Input belt DirectBeltInputBehaviour missing");
            ItemStack rem = inBelt.handleInsertion(new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 4)), Direction.DOWN, false);
            assertTrue(helper, rem.isEmpty(), "Input belt refused iron ingots");

            // Feed copper ingot into backpressure lift
            DirectBeltInputBehaviour bpInput = BlockEntityBehaviour.get(level, bpBottom, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, bpInput != null, "Backpressure lift input missing");
            bpInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.COPPER_INGOT, 5)), Direction.SOUTH, false);
        });

        helper.runAfterDelay(40, () -> {
            DirectBeltInputBehaviour bpInput = BlockEntityBehaviour.get(level, bpBottom, DirectBeltInputBehaviour.TYPE);
            if (bpInput != null) {
                bpInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.GOLD_NUGGET, 7)), Direction.SOUTH, false);
            }
        });

        helper.runAfterDelay(220, () -> {
            DepotBlockEntity catchDepot = (DepotBlockEntity) level.getBlockEntity(catchDepotPos);
            assertTrue(helper, catchDepot != null && catchDepot.getHeldItem().is(Items.IRON_INGOT) && catchDepot.getHeldItem().getCount() == 4,
                    "Expected 4 iron ingots to flow Belt -> Lift -> Belt -> Depot, got " + (catchDepot == null ? "null" : catchDepot.getHeldItem()));

            ConveyorLiftBlockEntity bpCtrl = (ConveyorLiftBlockEntity) level.getBlockEntity(bpBottom);
            assertTrue(helper, bpCtrl != null && bpCtrl.getInventory().getItemCount() == 2,
                    "Backpressure lift should safely hold both queued stacks without loss, count=" + (bpCtrl == null ? -1 : bpCtrl.getInventory().getItemCount()));
            helper.succeed();
        });
    }

    private static void packageTransportAndEjection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(2);
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -128);

        ItemStack pkg = PackageItem.containing(List.of(new ItemStack(Items.REDSTONE, 16)));
        PackageItem.addAddress(pkg, "Factory-A");
        assertTrue(helper, PackageItem.isPackage(pkg), "Test package stack must be a PackageItem");

        helper.runAfterDelay(12, () -> {
            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, input != null, "Lift bottom input missing");
            ItemStack rem = input.handleInsertion(new TransportedItemStack(pkg.copy()), Direction.SOUTH, false);
            assertTrue(helper, rem.isEmpty(), "Lift refused PackageItem");
        });

        helper.runAfterDelay(110, () -> {
            AABB searchBox = new AABB(top.east()).inflate(3.0);
            List<PackageEntity> packages = level.getEntitiesOfClass(PackageEntity.class, searchBox);
            assertTrue(helper, !packages.isEmpty(), "Expected PackageEntity ejected out of open top mouth");
            ItemStack ejectedBox = packages.get(0).getBox();
            assertTrue(helper, PackageItem.isPackage(ejectedBox), "Ejected entity must hold a PackageItem");
            assertTrue(helper, "Factory-A".equals(PackageItem.getAddress(ejectedBox)), "Package address must be preserved, got " + PackageItem.getAddress(ejectedBox));
            helper.succeed();
        });
    }

    private static void sneakWrenchDismantle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 4, Direction.NORTH, Direction.SOUTH);

        // Apply 1 Andesite Casing + 1 Brass Casing
        level.setBlock(bottom.above(1), level.getBlockState(bottom.above(1)).setValue(LiftBlockProperties.CASING, LiftBlockProperties.Casing.ANDESITE), 3);
        level.setBlock(bottom.above(2), level.getBlockState(bottom.above(2)).setValue(LiftBlockProperties.CASING, LiftBlockProperties.Casing.BRASS), 3);

        // Put 1 Gold Ingot inside lift inventory
        ConveyorLiftBlockEntity ctrl = (ConveyorLiftBlockEntity) level.getBlockEntity(bottom);
        assertTrue(helper, ctrl != null, "Controller BE missing");
        ctrl.getInventory().tryInsertAtPort(true, new TransportedItemStack(new ItemStack(Items.GOLD_INGOT, 1)), Direction.SOUTH, false);

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        wrenchBlock(level, player, wrench, bottom.above(1), true);

        for (int i = 0; i < 4; i++) {
            assertTrue(helper, level.getBlockState(bottom.above(i)).isAir(), "Segment " + i + " should be removed");
        }
        assertTrue(helper, countItem(player, ConveyorLiftRegistry.CONVEYOR_LIFT_ITEM.get()) == 1, "Player should receive exactly 1 conveyor_lift item");
        assertTrue(helper, countItem(player, AllBlocks.ANDESITE_CASING.get().asItem()) == 1, "Player should receive 1 refunded Andesite Casing");
        assertTrue(helper, countItem(player, AllBlocks.BRASS_CASING.get().asItem()) == 1, "Player should receive 1 refunded Brass Casing");

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(bottom).inflate(3.0, 5.0, 3.0));
        boolean foundGold = drops.stream().anyMatch(e -> e.getItem().is(Items.GOLD_INGOT));
        assertTrue(helper, foundGold, "Carried Gold Ingot should drop safely on dismantle");
        helper.succeed();
    }

    private static void funnelChestAndManual(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);

        // Part A: Lift -> Andesite Funnel -> Chest
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(2);
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -128);

        BlockPos funnelPos = top.east();
        BlockPos chestPos = top.east(2);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(funnelPos, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, Direction.WEST)
                .setValue(FunnelBlock.EXTRACTING, false));

        // Manual insert via right-click on bottom port with Lapis Lazuli
        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI, 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, lapis);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, bottom);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Manual right-click insert should accept lapis stack");

        // Part B: Idle lift manual insert & empty-hand extract
        BlockPos idleBottom = helper.absolutePos(new BlockPos(10, 1, 5));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, idleBottom, 3, Direction.NORTH, Direction.NORTH);
        ItemStack coal = new ItemStack(Items.COAL, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, coal);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, idleBottom);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Idle lift should accept manual insert");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(idleBottom), Direction.NORTH, idleBottom, false);
        level.getBlockState(idleBottom).useWithoutItem(level, player, hit);
        assertTrue(helper, countItem(player, Items.COAL) == 4, "Empty-hand right-click should retrieve 4 coal");

        helper.runAfterDelay(120, () -> {
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
            assertTrue(helper, chest != null, "Destination chest missing");
            int found = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.LAPIS_LAZULI)) {
                    found += s.getCount();
                }
            }
            assertTrue(helper, found == 6, "Expected 6 lapis delivered Lift -> Funnel -> Chest, got " + found);
            helper.succeed();
        });
    }

    private static void survivalBreakRefunds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, 4, Direction.NORTH, Direction.EAST);

        level.setBlock(bottom.above(1), level.getBlockState(bottom.above(1)).setValue(LiftBlockProperties.CASING, LiftBlockProperties.Casing.ANDESITE), 3);
        ConveyorLiftBlockEntity ctrl = (ConveyorLiftBlockEntity) level.getBlockEntity(bottom);
        assertTrue(helper, ctrl != null, "Controller missing");
        ctrl.getInventory().tryInsertAtPort(true, new TransportedItemStack(new ItemStack(Items.QUARTZ, 2)), Direction.SOUTH, false);

        BlockPos breakPos = bottom.above(2);
        BlockState breakState = level.getBlockState(breakPos);
        breakState.getBlock().playerWillDestroy(level, breakPos, breakState, player);
        level.removeBlock(breakPos, false);

        for (int i = 0; i < 4; i++) {
            assertTrue(helper, level.getBlockState(bottom.above(i)).isAir(), "Segment " + i + " should be removed on break");
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(bottom).inflate(3.0, 5.0, 3.0));
        int liftDrops = drops.stream().filter(e -> e.getItem().is(ConveyorLiftRegistry.CONVEYOR_LIFT_ITEM.get())).mapToInt(e -> e.getItem().getCount()).sum();
        int casingDrops = drops.stream().filter(e -> e.getItem().is(AllBlocks.ANDESITE_CASING.get().asItem())).mapToInt(e -> e.getItem().getCount()).sum();
        int quartzDrops = drops.stream().filter(e -> e.getItem().is(Items.QUARTZ)).mapToInt(e -> e.getItem().getCount()).sum();
        assertTrue(helper, liftDrops == 1, "Expected exactly 1 conveyor_lift drop, got " + liftDrops);
        assertTrue(helper, casingDrops == 1, "Expected 1 Andesite Casing drop, got " + casingDrops);
        assertTrue(helper, quartzDrops == 2, "Expected 2 Quartz drops, got " + quartzDrops);
        helper.succeed();
    }

    private static void enclosedLift(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = fakePlayer(helper, false);
        EnclosedConveyorLiftBlock enclosed = ConveyorLiftRegistry.ENCLOSED_CONVEYOR_LIFT_BLOCK.get();
        ItemStack stack = new ItemStack(enclosed, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        BlockPos topSupport = helper.absolutePos(new BlockPos(4, 5, 3));
        level.setBlockAndUpdate(topSupport, Blocks.STONE.defaultBlockState());
        useItem(level, player, stack, floor, Direction.UP);
        useItem(level, player, stack, topSupport, Direction.SOUTH);

        BlockPos bottom = floor.above();
        for (int i = 0; i < 4; i++) {
            BlockState state = level.getBlockState(bottom.above(i));
            assertTrue(helper, state.is(enclosed), "Enclosed item must place enclosed segments, index " + i);
            assertTrue(helper, level.getBlockEntity(bottom.above(i)) instanceof ConveyorLiftBlockEntity, "Block entity missing at " + i);
            assertTrue(helper, state.getValue(EnclosedConveyorLiftBlock.HOOD) == (i == 1), "Only the segment above the bottom holds its mouth, index " + i);
        }

        // The Wrench swaps glass for a closed wall, one segment at a time
        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        BlockPos mid = bottom.above(1);
        assertTrue(helper, level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock.WINDOW), "Starts with glass");
        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, !level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock.WINDOW), "Wrench closes the window");
        assertTrue(helper, level.getBlockState(mid.above()).getValue(EnclosedConveyorLiftBlock.WINDOW), "The next segment keeps its window");
        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock.WINDOW), "Wrench opens the window again");

        wrenchBlock(level, player, wrench, mid, true);
        assertTrue(helper, level.getBlockState(bottom).isAir(), "Sneak + Wrench dismantles the enclosed lift");
        assertTrue(helper, countItem(player, enclosed.asItem()) == 1, "The enclosed lift gives its own item back");
        assertTrue(helper, countItem(player, ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get().asItem()) == 0, "And not the open one");
        helper.succeed();
    }

    /** Cargo must be on a tray whenever it is not standing in a mouth, also while the lift is blocked. */
    private static void cargoRidesTrays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int height = 5;
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, height, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -96);
        BlockPos barrier = bottom.above(height - 1).east();
        level.setBlockAndUpdate(barrier, Blocks.STONE.defaultBlockState());

        int[] inserted = {0};
        float[] blockedPhase = {Float.NaN};
        helper.onEachTick(() -> {
            if (!(level.getBlockEntity(bottom) instanceof ConveyorLiftBlockEntity lift)) {
                return;
            }
            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            if (inserted[0] < 4 && input != null && input.canInsertFromSide(Direction.SOUTH) && !input.isOccupied(Direction.SOUTH)
                    && input.handleInsertion(new TransportedItemStack(new ItemStack(Items.IRON_INGOT)), Direction.SOUTH, false).isEmpty()) {
                inserted[0]++;
            }
            float phase = lift.getInventory().trayPhase(1.0f);
            for (TransportedItemStack cargo : lift.getInventory().getItems()) {
                if (cargo.sideOffset != 0.0f) {
                    continue;
                }
                float distance = cargo.beltPosition - ConveyorLiftCircuit.portPosition(true, height);
                float offTray = ConveyorLiftCircuit.phaseDifference(phase, distance);
                assertTrue(helper, Math.abs(offTray) < 0.002f, "Cargo is " + offTray + " blocks off its tray");
                double surface = ConveyorLiftCircuit.trayPose(distance, height).y() + ConveyorLiftCircuit.SURFACE;
                double shown = lift.getInventory().cargoPosition(cargo, 1.0f).y;
                assertTrue(helper, Math.abs(shown - surface) < 0.002, "Cargo floats " + (shown - surface) + " blocks above its tray");
            }
        });

        helper.runAfterDelay(110, () -> {
            ConveyorLiftBlockEntity lift = (ConveyorLiftBlockEntity) level.getBlockEntity(bottom);
            assertTrue(helper, inserted[0] == 4, "The lift should have taken 4 items, took " + inserted[0]);
            assertTrue(helper, lift != null && lift.getInventory().getItemCount() == 4, "A blocked lift must keep its cargo");
            blockedPhase[0] = lift.getInventory().trayPhase(1.0f);
        });
        helper.runAfterDelay(120, () -> {
            ConveyorLiftBlockEntity lift = (ConveyorLiftBlockEntity) level.getBlockEntity(bottom);
            assertTrue(helper, lift != null && lift.getInventory().trayPhase(1.0f) == blockedPhase[0], "Trays must stop with the cargo while the exit is blocked");
            level.setBlockAndUpdate(barrier, Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(170, () -> {
            ConveyorLiftBlockEntity lift = (ConveyorLiftBlockEntity) level.getBlockEntity(bottom);
            assertTrue(helper, lift != null && lift.getInventory().getItemCount() == 0, "All cargo should leave once the exit is free");
            helper.succeed();
        });
    }

    private static void curtainsAndThroughput(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int height = 3;
        int rpm = 128;
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottom, height, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, bottom.east(), Direction.WEST, -rpm);

        int[] inserted = {0};
        helper.onEachTick(() -> {
            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            if (helper.getTick() < 12 || input == null || !input.canInsertFromSide(Direction.SOUTH) || input.isOccupied(Direction.SOUTH)) {
                return;
            }
            LiftCurtain curtain = ((ConveyorLiftBlockEntity) level.getBlockEntity(bottom)).getInventory().curtain(true);
            int before = curtain.pushes();
            input.handleInsertion(new TransportedItemStack(new ItemStack(Items.COBBLESTONE)), Direction.SOUTH, false);
            assertTrue(helper, curtain.pushes() != before && (curtain.pushes() & 1) == 1, "Cargo going in must push the curtain inwards");
            inserted[0]++;
        });
        helper.runAfterDelay(212, () -> {
            ConveyorLiftInventory inventory = ((ConveyorLiftBlockEntity) level.getBlockEntity(bottom)).getInventory();
            int left = inserted[0] - inventory.getItemCount();
            int pushes = inventory.curtain(false).pushes();
            assertTrue(helper, pushes >> 1 == left && (pushes & 1) == 0, "Every item going out must push the curtain outwards, " + (pushes >> 1) + " pushes for " + left + " items");
            // A full belt carries one item per block, so this is what arrives in 200 ticks.
            float belt = 200 * ConveyorLiftMath.beltLinearSpeed(rpm);
            assertTrue(helper, inserted[0] >= belt * 0.97f, "The lift must keep up with a full belt: took " + inserted[0] + " of " + belt);
            helper.succeed();
        });
    }

    /** Lifts and belts at the same speed: one full belt, one with gaps, and one that feeds the top of a lift going down. */
    private static void traysMeetTheBelt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int height = 3;
        int rpm = 32;
        float[] gaps = {1.0f, 1.5f, 1.0f};
        BlockPos[] bottoms = new BlockPos[gaps.length];
        BlockPos[] feeds = new BlockPos[gaps.length];
        for (int i = 0; i < gaps.length; i++) {
            boolean up = i < 2;
            bottoms[i] = helper.absolutePos(new BlockPos(3 + 4 * i, 1, 7));
            ConveyorLiftItem.placeLift(ConveyorLiftRegistry.CONVEYOR_LIFT_BLOCK.get(), level, bottoms[i], height,
                    up ? Direction.NORTH : Direction.SOUTH, up ? Direction.SOUTH : Direction.NORTH);
            BlockPos entry = up ? bottoms[i] : bottoms[i].above(height - 1);
            feeds[i] = entry.north(4);
            placeHorizontalBelt(level, feeds[i], entry.north(), Direction.Axis.X);
            placeMotor(level, feeds[i].east(), Direction.WEST, -rpm);
            placeMotor(level, bottoms[i].east(), Direction.WEST, -rpm);
        }

        int[] sent = new int[gaps.length];
        int[] taken = new int[gaps.length];
        int[] waited = new int[gaps.length];
        float[] next = new float[gaps.length];
        helper.onEachTick(() -> {
            if (helper.getTick() < 15) {
                return;
            }
            for (int i = 0; i < gaps.length; i++) {
                DirectBeltInputBehaviour feed = BlockEntityBehaviour.get(level, feeds[i], DirectBeltInputBehaviour.TYPE);
                if (helper.getTick() >= next[i] && feed != null && !feed.isOccupied(Direction.SOUTH)
                        && feed.handleInsertion(new TransportedItemStack(new ItemStack(Items.IRON_INGOT)), Direction.SOUTH, false).isEmpty()) {
                    next[i] = helper.getTick() + gaps[i] / ConveyorLiftMath.beltLinearSpeed(rpm);
                    sent[i]++;
                }
                ConveyorLiftBlockEntity lift = (ConveyorLiftBlockEntity) level.getBlockEntity(bottoms[i]);
                boolean up = lift.isMovingUp();
                assertTrue(helper, up == i < 2, "Lift " + i + " moves the wrong way");
                boolean waiting = lift.getInventory().getItems().stream().anyMatch(item -> item.sideOffset != 0.0f
                        && ConveyorLiftCircuit.isNearTop(item.beltPosition, height) != up);
                if (waiting) {
                    waited[i]++;
                    assertTrue(helper, taken[i] < 2 || waited[i] <= 2,
                            "Item " + taken[i] + " of lift " + i + " has waited " + waited[i] + " ticks for a tray");
                } else if (waited[i] > 0) {
                    waited[i] = 0;
                    taken[i]++;
                }
            }
        });
        helper.runAfterDelay(400, () -> {
            for (int i = 0; i < gaps.length; i++) {
                assertTrue(helper, sent[i] > 12 && taken[i] >= sent[i] - 6, "Lift " + i + " took " + taken[i] + " of " + sent[i] + " items");
            }
            helper.succeed();
        });
    }

    // --- Helpers ---

    private static ServerPlayer fakePlayer(GameTestHelper helper, boolean creative) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "lift-test"));
        player.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        player.getInventory().clearContent();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static void useItem(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit));
    }

    private static void wrenchBlock(ServerLevel level, ServerPlayer player, ItemStack wrench, BlockPos pos, boolean sneak) {
        player.setShiftKeyDown(sneak);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        UseOnContext ctx = new UseOnContext(level, player, InteractionHand.MAIN_HAND, wrench, hit);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ConveyorLiftBlock lift) {
            if (sneak) {
                lift.onSneakWrenched(state, ctx);
            } else {
                lift.onWrenched(state, ctx);
            }
        }
        player.setShiftKeyDown(false);
    }

    private static void rightClickBlock(ServerLevel level, ServerPlayer player, InteractionHand hand, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        level.getBlockState(pos).useItemOn(player.getItemInHand(hand), level, player, hand, hit);
    }

    private static void placeMotor(ServerLevel level, BlockPos pos, Direction facing, int rpm) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
        if (level.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor) {
            motor.generatedSpeed.setValue(rpm);
            motor.updateGeneratedRotation();
        }
    }

    private static void placeHorizontalBelt(ServerLevel level, BlockPos start, BlockPos end, Direction.Axis shaftAxis) {
        BlockState shaft = AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, shaftAxis);
        level.setBlockAndUpdate(start, shaft);
        level.setBlockAndUpdate(end, shaft);
        BeltConnectorItem.createBelts(level, start, end);
    }

    private static int countItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }
}
