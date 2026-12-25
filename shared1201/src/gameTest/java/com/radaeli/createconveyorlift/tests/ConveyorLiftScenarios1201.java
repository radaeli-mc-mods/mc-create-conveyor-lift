package com.radaeli.createconveyorlift.tests;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import com.radaeli.createconveyorlift.shared1201.LiftBlockProperties1201;
import com.radaeli.createconveyorlift.shared1201.LiftPlatform1201;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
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
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ConveyorLiftScenarios1201 {
    private static final String TEMPLATE = CreateConveyorLiftCommon.MOD_ID + ":empty";

    private ConveyorLiftScenarios1201() {
    }

    public static List<TestFunction> generate() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("placement_two_click_and_single_item_cost", 40, ConveyorLiftScenarios1201::placementTwoClick));
        tests.add(test("wrench_rotate_ports_and_toggle_window", 40, ConveyorLiftScenarios1201::wrenchRotateAndWindow));
        tests.add(test("casing_apply_swap_and_remove", 40, ConveyorLiftScenarios1201::casingApplySwapRemove));
        tests.add(test("kinetics_power_bottom_and_top_rotated", 60, ConveyorLiftScenarios1201::kineticsRotatedPorts));
        tests.add(test("vertical_transport_up_and_reverse_down", 240, ConveyorLiftScenarios1201::verticalTransportUpAndDown));
        tests.add(test("direct_belt_to_lift_to_belt_and_backpressure", 260, ConveyorLiftScenarios1201::beltToLiftToBeltAndBackpressure));
        tests.add(test("package_transport_and_entity_ejection", 200, ConveyorLiftScenarios1201::packageTransportAndEjection));
        tests.add(test("sneak_wrench_dismantle_refunds", 60, ConveyorLiftScenarios1201::sneakWrenchDismantle));
        tests.add(test("funnel_chest_and_manual_interactions", 180, ConveyorLiftScenarios1201::funnelChestAndManual));
        tests.add(test("survival_break_refunds_single_lift", 60, ConveyorLiftScenarios1201::survivalBreakRefunds));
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
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        ItemStack stack = new ItemStack(LiftPlatform1201.get().item(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        BlockPos floorPos = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(floorPos, Blocks.STONE.defaultBlockState());
        BlockPos topAnchorSupport = helper.absolutePos(new BlockPos(4, 6, 3));
        level.setBlockAndUpdate(topAnchorSupport, Blocks.STONE.defaultBlockState());

        useItem(level, player, stack, floorPos, Direction.UP);
        assertTrue(helper, ConveyorLiftItem1201.hasPendingStart(stack), "Expected pending start anchor after 1st click");

        useItem(level, player, stack, topAnchorSupport, Direction.SOUTH);
        assertTrue(helper, !ConveyorLiftItem1201.hasPendingStart(stack), "Pending start anchor should clear after 2nd click");
        assertTrue(helper, stack.getCount() == 1, "Expected 1 conveyor_lift consumed, remaining=" + stack.getCount());

        BlockPos bottomPos = helper.absolutePos(new BlockPos(4, 2, 4));
        for (int i = 0; i < 5; i++) {
            BlockState state = level.getBlockState(bottomPos.above(i));
            assertTrue(helper, state.is(LiftPlatform1201.get().block()), "Missing lift segment at index " + i);
            assertTrue(helper, state.getValue(ConveyorLiftBlock1201.WINDOW), "Lift must start exposed (WINDOW=true)");
            LiftBlockProperties1201.Part expectedPart = i == 0 ? LiftBlockProperties1201.Part.BOTTOM
                    : (i == 4 ? LiftBlockProperties1201.Part.TOP : LiftBlockProperties1201.Part.MIDDLE);
            assertTrue(helper, state.getValue(LiftBlockProperties1201.PART) == expectedPart, "Wrong part at index " + i);
            ConveyorLiftBlockEntity1201 be = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomPos.above(i));
            assertTrue(helper, be != null && be.getControllerPos().equals(bottomPos) && be.getLiftHeight() == 5, "Controller link broken at " + i);
        }
        helper.succeed();
    }

    private static void wrenchRotateAndWindow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem1201.placeLift(level, bottom, 4, Direction.NORTH, Direction.NORTH);

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockPos top = bottom.above(3);
        wrenchBlock(level, player, wrench, top, false);
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "TOP should rotate to EAST");
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock1201.FACING) == Direction.NORTH, "BOTTOM should stay NORTH");

        wrenchBlock(level, player, wrench, top, false);
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.FACING) == Direction.SOUTH, "TOP should rotate to SOUTH");

        BlockPos mid1 = bottom.above(1);
        BlockPos mid2 = bottom.above(2);
        assertTrue(helper, level.getBlockState(mid1).getValue(ConveyorLiftBlock1201.WINDOW), "mid1 should start WINDOW=true");
        wrenchBlock(level, player, wrench, mid1, false);
        assertTrue(helper, !level.getBlockState(mid1).getValue(ConveyorLiftBlock1201.WINDOW), "mid1 should toggle to WINDOW=false");
        assertTrue(helper, level.getBlockState(mid2).getValue(ConveyorLiftBlock1201.WINDOW), "mid2 should remain WINDOW=true");

        wrenchBlock(level, player, wrench, bottom, false);
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "BOTTOM should rotate to EAST");
        assertTrue(helper, level.getBlockState(mid1).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "MIDDLE should sync facing to EAST");
        helper.succeed();
    }

    private static void casingApplySwapRemove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(level, bottom, 3, Direction.NORTH, Direction.SOUTH);
        BlockPos mid = bottom.above(1);

        ItemStack andesite = new ItemStack(AllBlocks.ANDESITE_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, andesite);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.ANDESITE, "Expected ANDESITE casing");
        assertTrue(helper, andesite.isEmpty(), "Andesite casing should be consumed");

        ItemStack brass = new ItemStack(AllBlocks.BRASS_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, brass);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.BRASS, "Expected BRASS casing");
        assertTrue(helper, countItem(player, AllBlocks.ANDESITE_CASING.get().asItem()) == 1, "Old Andesite casing should be refunded");

        ItemStack brass2 = new ItemStack(AllBlocks.BRASS_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, brass2);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.NONE, "Expected NONE casing");
        assertTrue(helper, countItem(player, AllBlocks.BRASS_CASING.get().asItem()) >= 1, "Brass casing should be refunded");
        helper.succeed();
    }

    private static void kineticsRotatedPorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottomA = helper.absolutePos(new BlockPos(4, 1, 4));
        ConveyorLiftItem1201.placeLift(level, bottomA, 4, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottomA.east(), Direction.WEST, 64);

        BlockPos bottomB = helper.absolutePos(new BlockPos(8, 1, 4));
        ConveyorLiftItem1201.placeLift(level, bottomB, 4, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, bottomB.above(3).east(), Direction.WEST, -64);

        helper.runAfterDelay(15, () -> {
            ConveyorLiftBlockEntity1201 ctrlA = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomA);
            ConveyorLiftBlockEntity1201 topA = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomA.above(3));
            assertTrue(helper, ctrlA != null && Math.abs(ctrlA.getSpeed()) == 64.0f, "Lift A bottom speed expected 64");
            assertTrue(helper, topA != null && Math.abs(topA.getSpeed()) == 64.0f, "Lift A top speed expected 64");
            assertTrue(helper, ctrlA.isMovingUp(), "Lift A should move UP");

            ConveyorLiftBlockEntity1201 ctrlB = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomB);
            ConveyorLiftBlockEntity1201 topB = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomB.above(3));
            assertTrue(helper, topB != null && Math.abs(topB.getSpeed()) == 64.0f, "Lift B top speed expected 64");
            assertTrue(helper, ctrlB != null && Math.abs(ctrlB.getSpeed()) == 64.0f, "Lift B bottom speed expected 64 when powered from TOP");
            assertTrue(helper, ctrlB.isMovingUp(), "Lift B should move UP");
            helper.succeed();
        });
    }

    private static void verticalTransportUpAndDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(3);
        ConveyorLiftItem1201.placeLift(level, bottom, 4, Direction.NORTH, Direction.EAST);

        BlockPos topDepotPos = top.east();
        level.setBlockAndUpdate(topDepotPos, AllBlocks.DEPOT.getDefaultState());
        BlockPos bottomDepotPos = bottom.north();
        level.setBlockAndUpdate(bottomDepotPos, AllBlocks.DEPOT.getDefaultState());

        BlockPos motorPos = bottom.east();
        placeMotor(level, motorPos, Direction.WEST, 128);

        helper.runAfterDelay(10, () -> {
            DirectBeltInputBehaviour bottomInput = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, bottomInput != null && bottomInput.canInsertFromSide(Direction.SOUTH), "Bottom input should accept from SOUTH");
            ItemStack rem = bottomInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.DIAMOND, 3)), Direction.SOUTH, false);
            assertTrue(helper, rem.isEmpty(), "Bottom input should accept diamonds");
        });

        helper.runAfterDelay(90, () -> {
            DepotBlockEntity topDepot = (DepotBlockEntity) level.getBlockEntity(topDepotPos);
            assertTrue(helper, topDepot != null && topDepot.getHeldItem().is(Items.DIAMOND) && topDepot.getHeldItem().getCount() == 3,
                    "Expected 3 diamonds on top Depot");

            topDepot.setHeldItem(ItemStack.EMPTY);
            CreativeMotorBlockEntity motor = (CreativeMotorBlockEntity) level.getBlockEntity(motorPos);
            assertTrue(helper, motor != null, "Motor missing");
            motor.generatedSpeed.setValue(-128);
            motor.updateGeneratedRotation();
        });

        helper.runAfterDelay(105, () -> {
            DirectBeltInputBehaviour topInput = BlockEntityBehaviour.get(level, top, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, topInput != null && topInput.canInsertFromSide(Direction.WEST), "Top input should accept from WEST when moving DOWN");
            ItemStack rem = topInput.handleInsertion(new TransportedItemStack(new ItemStack(Items.EMERALD, 2)), Direction.WEST, false);
            assertTrue(helper, rem.isEmpty(), "Top input should accept emeralds");
        });

        helper.runAfterDelay(210, () -> {
            DepotBlockEntity bottomDepot = (DepotBlockEntity) level.getBlockEntity(bottomDepotPos);
            assertTrue(helper, bottomDepot != null && bottomDepot.getHeldItem().is(Items.EMERALD) && bottomDepot.getHeldItem().getCount() == 2,
                    "Expected 2 emeralds on bottom Depot after reversal");
            helper.succeed();
        });
    }

    private static void beltToLiftToBeltAndBackpressure(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, 128);

        BlockPos inBeltStart = helper.absolutePos(new BlockPos(6, 1, 3));
        BlockPos inBeltEnd = helper.absolutePos(new BlockPos(6, 1, 5));
        placeHorizontalBelt(level, inBeltStart, inBeltEnd, Direction.Axis.X);
        placeMotor(level, inBeltStart.east(), Direction.WEST, -128);

        BlockPos outBeltStart = helper.absolutePos(new BlockPos(7, 3, 6));
        BlockPos outBeltEnd = helper.absolutePos(new BlockPos(9, 3, 6));
        placeHorizontalBelt(level, outBeltStart, outBeltEnd, Direction.Axis.Z);
        placeMotor(level, outBeltStart.south(), Direction.NORTH, 128);
        BlockPos catchDepotPos = helper.absolutePos(new BlockPos(10, 3, 6));
        level.setBlockAndUpdate(catchDepotPos, AllBlocks.DEPOT.getDefaultState());

        BlockPos bpBottom = helper.absolutePos(new BlockPos(12, 1, 6));
        ConveyorLiftItem1201.placeLift(level, bpBottom, 3, Direction.NORTH, Direction.NORTH);
        level.setBlockAndUpdate(bpBottom.above(2).north(), Blocks.STONE.defaultBlockState());
        placeMotor(level, bpBottom.east(), Direction.WEST, 128);

        helper.runAfterDelay(12, () -> {
            DirectBeltInputBehaviour inBelt = BlockEntityBehaviour.get(level, inBeltStart, DirectBeltInputBehaviour.TYPE);
            assertTrue(helper, inBelt != null, "Input belt DirectBeltInputBehaviour missing");
            ItemStack rem = inBelt.handleInsertion(new TransportedItemStack(new ItemStack(Items.IRON_INGOT, 4)), Direction.DOWN, false);
            assertTrue(helper, rem.isEmpty(), "Input belt refused iron ingots");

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
                    "Expected 4 iron ingots Belt -> Lift -> Belt -> Depot");

            ConveyorLiftBlockEntity1201 bpCtrl = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bpBottom);
            assertTrue(helper, bpCtrl != null && bpCtrl.getInventory().getItemCount() == 2,
                    "Backpressure lift should safely hold both queued stacks");
            helper.succeed();
        });
    }

    private static void packageTransportAndEjection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(2);
        ConveyorLiftItem1201.placeLift(level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, 128);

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
            assertTrue(helper, "Factory-A".equals(PackageItem.getAddress(ejectedBox)), "Package address must be preserved");
            helper.succeed();
        });
    }

    private static void sneakWrenchDismantle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem1201.placeLift(level, bottom, 4, Direction.NORTH, Direction.SOUTH);

        level.setBlock(bottom.above(1), level.getBlockState(bottom.above(1)).setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.ANDESITE), 3);
        level.setBlock(bottom.above(2), level.getBlockState(bottom.above(2)).setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.BRASS), 3);

        ConveyorLiftBlockEntity1201 ctrl = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
        assertTrue(helper, ctrl != null, "Controller BE missing");
        ctrl.getInventory().tryInsertAtPort(true, new TransportedItemStack(new ItemStack(Items.GOLD_INGOT, 1)), Direction.SOUTH, false);

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        wrenchBlock(level, player, wrench, bottom.above(1), true);

        for (int i = 0; i < 4; i++) {
            assertTrue(helper, level.getBlockState(bottom.above(i)).isAir(), "Segment " + i + " should be removed");
        }
        assertTrue(helper, countItem(player, LiftPlatform1201.get().item()) == 1, "Player should receive exactly 1 conveyor_lift item");
        assertTrue(helper, countItem(player, AllBlocks.ANDESITE_CASING.get().asItem()) == 1, "Player should receive 1 refunded Andesite Casing");
        assertTrue(helper, countItem(player, AllBlocks.BRASS_CASING.get().asItem()) == 1, "Player should receive 1 refunded Brass Casing");

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(bottom).inflate(3.0, 5.0, 3.0));
        boolean foundGold = drops.stream().anyMatch(e -> e.getItem().is(Items.GOLD_INGOT));
        assertTrue(helper, foundGold, "Carried Gold Ingot should drop safely on dismantle");
        helper.succeed();
    }

    private static void funnelChestAndManual(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);

        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        BlockPos top = bottom.above(2);
        ConveyorLiftItem1201.placeLift(level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, 128);

        BlockPos funnelPos = top.east();
        BlockPos chestPos = top.east(2);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(funnelPos, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, Direction.WEST)
                .setValue(FunnelBlock.EXTRACTING, false));

        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI, 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, lapis);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, bottom);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Manual right-click insert should accept lapis stack");

        BlockPos idleBottom = helper.absolutePos(new BlockPos(10, 1, 5));
        ConveyorLiftItem1201.placeLift(level, idleBottom, 3, Direction.NORTH, Direction.NORTH);
        ItemStack coal = new ItemStack(Items.COAL, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, coal);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, idleBottom);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Idle lift should accept manual insert");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, idleBottom);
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
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem1201.placeLift(level, bottom, 4, Direction.NORTH, Direction.EAST);

        level.setBlock(bottom.above(1), level.getBlockState(bottom.above(1)).setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.ANDESITE), 3);
        ConveyorLiftBlockEntity1201 ctrl = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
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
        int liftDrops = drops.stream().filter(e -> e.getItem().is(LiftPlatform1201.get().item())).mapToInt(e -> e.getItem().getCount()).sum();
        int casingDrops = drops.stream().filter(e -> e.getItem().is(AllBlocks.ANDESITE_CASING.get().asItem())).mapToInt(e -> e.getItem().getCount()).sum();
        int quartzDrops = drops.stream().filter(e -> e.getItem().is(Items.QUARTZ)).mapToInt(e -> e.getItem().getCount()).sum();
        assertTrue(helper, liftDrops == 1, "Expected exactly 1 conveyor_lift drop, got " + liftDrops);
        assertTrue(helper, casingDrops == 1, "Expected 1 Andesite Casing drop, got " + casingDrops);
        assertTrue(helper, quartzDrops == 2, "Expected 2 Quartz drops, got " + quartzDrops);
        helper.succeed();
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
        if (state.getBlock() instanceof ConveyorLiftBlock1201 lift) {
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
        level.getBlockState(pos).use(level, player, hand, hit);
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
