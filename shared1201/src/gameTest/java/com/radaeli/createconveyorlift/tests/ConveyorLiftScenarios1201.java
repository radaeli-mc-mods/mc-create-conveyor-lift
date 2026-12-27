package com.radaeli.createconveyorlift.tests;

import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftInventory1201;
import com.radaeli.createconveyorlift.shared1201.EnclosedConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import com.radaeli.createconveyorlift.shared1201.LiftBlockProperties1201;
import com.radaeli.createconveyorlift.shared1201.LiftHeadBlock1201;
import com.radaeli.createconveyorlift.shared1201.LiftPlatform1201;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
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
import net.minecraft.world.level.block.Block;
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
        tests.add(test("placement_turned_ports", 40, ConveyorLiftScenarios1201::turnPortsWhilePlacing));
        tests.add(test("wrench_rotate_ports_and_tracks", 40, ConveyorLiftScenarios1201::wrenchRotatePortsAndTracks));
        tests.add(test("casing_apply_swap_and_remove", 40, ConveyorLiftScenarios1201::casingApplySwapRemove));
        tests.add(test("casing_joints_and_wrench", 40, ConveyorLiftScenarios1201::casingJointsAndWrench));
        tests.add(test("brackets_and_every_casing", 40, ConveyorLiftScenarios1201::bracketsAndCasings));
        tests.add(test("top_shaft_drives_the_exit_belt", 200, ConveyorLiftScenarios1201::topShaftDrivesExitBelt));
        tests.add(test("saved_lift_gets_the_new_top_rotation", 200, ConveyorLiftScenarios1201::savedLiftGetsNewRotation));
        tests.add(test("solid_head_and_mouth_clicks", 40, ConveyorLiftScenarios1201::solidHeadAndMouthClicks));
        tests.add(test("saved_lift_is_refitted", 40, ConveyorLiftScenarios1201::savedLiftIsRefitted));
        tests.add(test("funnels_and_chutes_feed_every_segment", 240, ConveyorLiftScenarios1201::funnelsAndChutes));
        tests.add(test("kinetics_power_bottom_and_top_rotated", 60, ConveyorLiftScenarios1201::kineticsRotatedPorts));
        tests.add(test("vertical_transport_up_and_reverse_down", 240, ConveyorLiftScenarios1201::verticalTransportUpAndDown));
        tests.add(test("direct_belt_to_lift_to_belt_and_backpressure", 260, ConveyorLiftScenarios1201::beltToLiftToBeltAndBackpressure));
        tests.add(test("package_transport_and_entity_ejection", 200, ConveyorLiftScenarios1201::packageTransportAndEjection));
        tests.add(test("sneak_wrench_dismantle_refunds", 60, ConveyorLiftScenarios1201::sneakWrenchDismantle));
        tests.add(test("funnel_chest_and_manual_interactions", 180, ConveyorLiftScenarios1201::funnelChestAndManual));
        tests.add(test("survival_break_refunds_single_lift", 60, ConveyorLiftScenarios1201::survivalBreakRefunds));
        tests.add(test("enclosed_lift_window_and_refund", 40, ConveyorLiftScenarios1201::enclosedLift));
        tests.add(test("cargo_rides_trays_and_stops_with_them", 200, ConveyorLiftScenarios1201::cargoRidesTrays));
        tests.add(test("curtains_and_full_belt_throughput", 240, ConveyorLiftScenarios1201::curtainsAndThroughput));
        tests.add(test("trays_meet_the_items_of_a_belt", 420, ConveyorLiftScenarios1201::traysMeetTheBelt));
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
            assertTrue(helper, state.getValue(ConveyorLiftBlock1201.TRACK) == level.getBlockState(bottomPos).getValue(ConveyorLiftBlock1201.FACING), "Tracks must follow the bottom at index " + i);
            LiftBlockProperties1201.Part expectedPart = i == 0 ? LiftBlockProperties1201.Part.BOTTOM
                    : (i == 4 ? LiftBlockProperties1201.Part.TOP : LiftBlockProperties1201.Part.MIDDLE);
            assertTrue(helper, state.getValue(LiftBlockProperties1201.PART) == expectedPart, "Wrong part at index " + i);
            ConveyorLiftBlockEntity1201 be = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottomPos.above(i));
            assertTrue(helper, be != null && be.getControllerPos().equals(bottomPos) && be.getLiftHeight() == 5, "Controller link broken at " + i);
        }
        helper.succeed();
    }

    private static void turnPortsWhilePlacing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        ItemStack stack = new ItemStack(LiftPlatform1201.get().item(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos support = helper.absolutePos(new BlockPos(4, 6, 3));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());

        ConveyorLiftItem1201.turnPort(player, true, Direction.EAST);
        assertTrue(helper, !ConveyorLiftItem1201.hasPendingStart(stack), "Turning must not start a placement");

        // Start at the top, so the second end is the bottom one.
        useItem(level, player, stack, support, Direction.SOUTH);
        Direction unturned = ConveyorLiftItem1201.getPendingStartFacing(stack);
        ConveyorLiftItem1201.turnPort(player, true, unturned.getClockWise());
        ConveyorLiftItem1201.turnPort(player, false, unturned.getCounterClockWise());
        ConveyorLiftItem1201.turnPort(player, false, Direction.UP);
        BlockPos floor = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        useItem(level, player, stack, floor, Direction.UP);
        BlockState top = level.getBlockState(helper.absolutePos(new BlockPos(4, 6, 4)));
        BlockState bottom = level.getBlockState(helper.absolutePos(new BlockPos(4, 2, 4)));
        assertTrue(helper, top.is(LiftPlatform1201.get().block()) && bottom.is(LiftPlatform1201.get().block()), "Lift was not placed");
        assertTrue(helper, top.getValue(ConveyorLiftBlock1201.FACING) == unturned.getClockWise(), "Top must face where the player turned it");
        assertTrue(helper, bottom.getValue(ConveyorLiftBlock1201.FACING) == unturned.getCounterClockWise(), "Bottom must face where the player turned it");
        assertTrue(helper, top.getValue(ConveyorLiftBlock1201.TRACK) == unturned.getCounterClockWise(), "Tracks must follow the turned bottom");

        // The next lift of the stack starts without the turns of this one.
        BlockPos otherFloor = helper.absolutePos(new BlockPos(6, 1, 6));
        level.setBlockAndUpdate(otherFloor, Blocks.STONE.defaultBlockState());
        useItem(level, player, stack, otherFloor, Direction.UP);
        assertTrue(helper, ConveyorLiftItem1201.getPendingStartFacing(stack) == unturned
                && ConveyorLiftItem1201.getEndFacing(stack, level, otherFloor, Direction.UP, player) == unturned, "Turns must not carry over");
        helper.succeed();
    }

    private static void wrenchRotatePortsAndTracks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(5, 1, 5));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 4, Direction.NORTH, Direction.NORTH);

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
        BlockState openMiddle = level.getBlockState(mid1);
        wrenchBlock(level, player, wrench, mid1, false);
        assertTrue(helper, level.getBlockState(mid1) == openMiddle, "An open middle segment has nothing to toggle");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.TRACK) == Direction.NORTH, "Turning the top mouth must not turn the tracks");

        wrenchBlock(level, player, wrench, bottom, false);
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "BOTTOM should rotate to EAST");
        assertTrue(helper, level.getBlockState(mid1).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "MIDDLE should sync facing to EAST");
        assertTrue(helper, level.getBlockState(mid2).getValue(ConveyorLiftBlock1201.TRACK) == Direction.EAST, "Tracks should follow the bottom");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.TRACK) == Direction.EAST, "Tracks inside the top should follow the bottom");
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.FACING) == Direction.SOUTH, "The top mouth should stay SOUTH");
        helper.succeed();
    }

    /** Segments join without a mark unless their skins differ, and the Wrench takes a casing off before anything else. */
    private static void casingJointsAndWrench(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        EnclosedConveyorLiftBlock1201 enclosed = LiftPlatform1201.get().enclosedBlock();
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(enclosed, level, bottom, 5, Direction.NORTH, Direction.EAST);
        BlockPos mid = bottom.above(2);
        assertJoints(helper, bottom, "A new lift", false, false, false, false, false);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllBlocks.COPPER_CASING.get(), 1));
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertJoints(helper, bottom, "One cased segment", false, false, true, true, false);

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.NONE, "The Wrench removes the casing");
        assertTrue(helper, level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "And leaves the window alone");
        assertTrue(helper, countItem(player, AllBlocks.COPPER_CASING.get().asItem()) == 1, "The casing goes back to the player");
        assertJoints(helper, bottom, "After the casing", false, false, false, false, false);

        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, !level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "The Wrench closes the window of a bare segment");
        assertJoints(helper, bottom, "One wall between windows", false, false, true, true, false);

        // A cased port loses its casing before it turns
        level.setBlockAndUpdate(bottom, level.getBlockState(bottom).setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.INDUSTRIAL_IRON));
        wrenchBlock(level, player, wrench, bottom, false);
        BlockState port = level.getBlockState(bottom);
        assertTrue(helper, port.getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.NONE && port.getValue(ConveyorLiftBlock1201.FACING) == Direction.NORTH, "First the casing of the port");
        wrenchBlock(level, player, wrench, bottom, false);
        assertTrue(helper, level.getBlockState(bottom).getValue(ConveyorLiftBlock1201.FACING) == Direction.EAST, "Then the port turns");
        for (int i = 0; i < 5; i++) {
            assertTrue(helper, level.getBlockState(bottom.above(i)).getValue(ConveyorLiftBlock1201.HOOD) == (i == 1), "Only the segment on the bottom holds its hood, index " + i);
        }
        helper.succeed();
    }

    /** The head is solid up to its roof, and only a click on a curtain puts items in the lift. */
    private static void solidHeadAndMouthClicks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        ConveyorLiftBlock1201 block = LiftPlatform1201.get().block();
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        BlockPos top = bottom.above(2);
        BlockPos head = top.above();
        level.setBlockAndUpdate(head, Blocks.STONE.defaultBlockState());
        assertTrue(helper, !ConveyorLiftItem1201.isColumnClear(level, bottom, 3), "A lift needs room for its head");
        level.removeBlock(head, false);
        assertTrue(helper, ConveyorLiftItem1201.isColumnClear(level, bottom, 3), "The column is free again");
        ConveyorLiftItem1201.placeLift(block, level, bottom, 3, Direction.NORTH, Direction.EAST);
        assertTrue(helper, level.getBlockState(head).getBlock() instanceof LiftHeadBlock1201, "The head fills the block above the lift");
        ConveyorLiftBlockEntity1201 lift = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);

        // On its sides and its back, and below its mouth, the lift is a block like any other
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 4));
        clickFace(level, player, head, Direction.SOUTH, 5);
        clickFace(level, player, top, Direction.WEST, 15);
        clickFace(level, player, bottom, Direction.SOUTH, 8);
        clickFace(level, player, bottom, Direction.NORTH, 6);
        for (BlockPos placed : List.of(head.south(), top.west(), bottom.south(), bottom.north())) {
            assertTrue(helper, level.getBlockState(placed).is(Blocks.STONE), "A stone should stand at " + placed.subtract(bottom));
        }
        assertTrue(helper, lift.getInventory().getItems().isEmpty(), "No stone should be in the lift");

        // The curtain of either mouth reaches up into the next block
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAPIS_LAZULI, 3));
        clickFace(level, player, bottom.above(), Direction.NORTH, 5);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "The upper half of the bottom curtain takes items");
        clickFace(level, player, bottom, Direction.NORTH, 15);
        assertTrue(helper, countItem(player, Items.LAPIS_LAZULI) == 3, "An empty hand takes them out again");
        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI, 3);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, lapis);
        clickFace(level, player, head, Direction.EAST, 3);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "The upper half of the top curtain takes items");

        // What is done to the head is done to the lift
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllBlocks.COPPER_CASING.get(), 1));
        clickFace(level, player, head, Direction.NORTH, 5);
        assertTrue(helper, level.getBlockState(top).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.COPPER, "The head takes a casing");
        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        clickFace(level, player, head, Direction.NORTH, 5);
        assertTrue(helper, level.getBlockState(top).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.NONE, "The Wrench takes it off");
        clickFace(level, player, head, Direction.NORTH, 5);
        assertTrue(helper, level.getBlockState(top).getValue(ConveyorLiftBlock1201.FACING) == Direction.SOUTH, "Then it turns the top mouth");

        level.destroyBlock(head, true);
        for (int i = 0; i <= 3; i++) {
            assertTrue(helper, level.getBlockState(bottom.above(i)).isAir(), "Nothing should be left at " + i);
        }
        int lifts = level.getEntitiesOfClass(ItemEntity.class, new AABB(bottom).inflate(3.0, 5.0, 3.0)).stream()
                .filter(drop -> drop.getItem().is(LiftPlatform1201.get().item())).mapToInt(drop -> drop.getItem().getCount()).sum();
        assertTrue(helper, lifts == 1, "Breaking the head drops one lift, got " + lifts);
        helper.succeed();
    }

    /** Lifts of earlier versions come without the side of their tracks, their hood and their head. */
    private static void savedLiftIsRefitted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConveyorLiftBlock1201 block = LiftPlatform1201.get().block();
        BlockPos free = helper.absolutePos(new BlockPos(4, 1, 6));
        BlockPos covered = helper.absolutePos(new BlockPos(9, 1, 6));
        level.setBlockAndUpdate(covered.above(4), Blocks.STONE.defaultBlockState());
        for (BlockPos bottom : List.of(free, covered)) {
            for (int i = 0; i < 4; i++) {
                level.setBlock(bottom.above(i), block.segmentState(i, 4, Direction.EAST, Direction.WEST)
                        .setValue(ConveyorLiftBlock1201.TRACK, Direction.NORTH).setValue(ConveyorLiftBlock1201.HOOD, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            ConveyorLiftBlock1201.initLift(level, bottom, 4);
        }
        helper.runAfterDelay(5, () -> {
            for (BlockPos bottom : List.of(free, covered)) {
                for (int i = 0; i < 4; i++) {
                    BlockState state = level.getBlockState(bottom.above(i));
                    assertTrue(helper, state.getValue(ConveyorLiftBlock1201.TRACK) == Direction.EAST, "The tracks follow the bottom at " + i);
                    assertTrue(helper, state.getValue(ConveyorLiftBlock1201.HOOD) == (i == 1), "Only the second segment has a hood, index " + i);
                }
                assertTrue(helper, level.getBlockState(bottom.above(3)).getValue(ConveyorLiftBlock1201.FACING) == Direction.WEST, "The top mouth stays");
            }
            assertTrue(helper, level.getBlockState(free.above(4)).getBlock() instanceof LiftHeadBlock1201, "The head becomes solid");
            assertTrue(helper, level.getBlockState(covered.above(4)).is(Blocks.STONE), "A block that is there already stays");
            helper.succeed();
        });
    }

    /** Funnels and Chutes reach every segment on any side. Belts and falling items only get in through the entry mouth. */
    private static void funnelsAndChutes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConveyorLiftBlock1201 block = LiftPlatform1201.get().block();

        // Funnels at the ends of the column, then on both mouths, of lifts that stand still
        BlockPos ends = helper.absolutePos(new BlockPos(3, 2, 3));
        ConveyorLiftItem1201.placeLift(block, level, ends, 3, Direction.NORTH, Direction.SOUTH);
        placeFunnel(level, ends.above(4), Direction.UP);
        placeFunnel(level, ends.below(), Direction.DOWN);
        placeFunnel(level, ends.above().west(), Direction.WEST);
        BlockPos mouths = helper.absolutePos(new BlockPos(7, 2, 3));
        ConveyorLiftItem1201.placeLift(block, level, mouths, 3, Direction.NORTH, Direction.SOUTH);
        placeFunnel(level, mouths.above(2).south(), Direction.SOUTH);
        placeFunnel(level, mouths.east(), Direction.EAST);

        // Chutes at the ends of another one. A fan blows up the lower one.
        BlockPos chutes = helper.absolutePos(new BlockPos(11, 4, 3));
        ConveyorLiftItem1201.placeLift(block, level, chutes, 3, Direction.NORTH, Direction.SOUTH);
        level.setBlockAndUpdate(chutes.above(4), AllBlocks.CHUTE.getDefaultState());
        level.setBlockAndUpdate(chutes.below(), AllBlocks.CHUTE.getDefaultState());
        level.setBlockAndUpdate(chutes.below(2), AllBlocks.ENCASED_FAN.getDefaultState().setValue(EncasedFanBlock.FACING, Direction.UP));
        placeMotor(level, chutes.below(3), Direction.UP, 256);

        // A lift that runs up and out into the open, with Funnels along its side and a Chute above its exit
        BlockPos up = helper.absolutePos(new BlockPos(10, 2, 9));
        ConveyorLiftItem1201.placeLift(block, level, up, 4, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, up.east(), Direction.WEST, -128);
        for (int i = 0; i < 4; i++) {
            placeFunnel(level, up.above(i).west(), Direction.WEST);
        }
        level.setBlockAndUpdate(up.above(5), AllBlocks.CHUTE.getDefaultState());

        // A lift that runs down, from a Chute to a Chute
        BlockPos running = helper.absolutePos(new BlockPos(5, 3, 9));
        ConveyorLiftItem1201.placeLift(block, level, running, 3, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, running.east(), Direction.WEST, 128);
        level.setBlockAndUpdate(running.above(4), AllBlocks.CHUTE.getDefaultState());
        level.setBlockAndUpdate(running.below(), AllBlocks.CHUTE.getDefaultState());
        level.setBlockAndUpdate(running.below(2), Blocks.CHEST.defaultBlockState());

        helper.runAfterDelay(30, () -> {
            assertFeeds(helper, ends, ends.above(4), "a Funnel on the head");
            assertFeeds(helper, ends, ends.below(), "a Funnel below the bottom");
            assertFeeds(helper, mouths, mouths.above(2).south(), "a Funnel on the top mouth");
            assertFeeds(helper, mouths, mouths.east(), "a Funnel beside the bottom mouth");
            // A Funnel that pulls takes cargo off a segment between the ports, and an item that falls on the head stays out
            assertFeeds(helper, ends, ends.above().west(), "a Funnel beside a middle segment");
            level.setBlockAndUpdate(ends.above().east(), AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                    .setValue(FunnelBlock.FACING, Direction.EAST).setValue(FunnelBlock.EXTRACTING, true));
            Vec3 aboveHead = Vec3.atBottomCenterOf(mouths.above(4)).add(0.0, 0.5, 0.0);
            level.addFreshEntity(new ItemEntity(level, aboveHead.x, aboveHead.y, aboveHead.z, new ItemStack(Items.EMERALD), 0.0, 0.0, 0.0));

            assertTrue(helper, ((ConveyorLiftBlockEntity1201) level.getBlockEntity(up)).getLiftMovementSpeed() > 0.0f, "This lift should run up");
            for (int i = 0; i < 4; i++) {
                assertFeeds(helper, up, up.above(i).west(), "a Funnel beside segment " + i);
            }
            assertDirectInput(helper, up, 4, 0, Direction.SOUTH);
            ((ChuteBlockEntity) level.getBlockEntity(up.above(5))).setItem(new ItemStack(Items.REDSTONE, 2));

            assertTrue(helper, ((ConveyorLiftBlockEntity1201) level.getBlockEntity(running)).getLiftMovementSpeed() < 0.0f, "This lift should run down");
            assertDirectInput(helper, running, 3, 2, Direction.NORTH);
            ((ChuteBlockEntity) level.getBlockEntity(chutes.above(4))).setItem(new ItemStack(Items.IRON_INGOT, 2));
            ((ChuteBlockEntity) level.getBlockEntity(chutes.below())).setItem(new ItemStack(Items.GOLD_INGOT, 2));
            ((ChuteBlockEntity) level.getBlockEntity(running.above(4))).setItem(new ItemStack(Items.DIAMOND, 2));
        });
        helper.runAfterDelay(200, () -> {
            assertTrue(helper, countDropped(level, up, Items.COAL) == 4, "All cargo of the Funnels leaves at the top, got " + countDropped(level, up, Items.COAL));
            assertTrue(helper, countDropped(level, up, Items.REDSTONE) == 2, "So does what the Chute drops on the exit port");
            List<TransportedItemStack> held = ((ConveyorLiftBlockEntity1201) level.getBlockEntity(mouths)).getInventory().getItems();
            assertTrue(helper, held.stream().anyMatch(i -> i.beltPosition > 2.0f), "The top port holds cargo");
            assertTrue(helper, held.stream().noneMatch(i -> i.stack.is(Items.EMERALD)) && countDropped(level, mouths, Items.EMERALD) == 1,
                    "An item that falls on the head stays out of the lift");
            assertTrue(helper, countDropped(level, ends, Items.COAL) >= 1, "The pulling Funnel takes cargo off the lift");
            List<TransportedItemStack> items = ((ConveyorLiftBlockEntity1201) level.getBlockEntity(chutes)).getInventory().getItems();
            assertTrue(helper, items.stream().anyMatch(i -> i.stack.is(Items.IRON_INGOT) && i.beltPosition > 2.0f), "The Chute above feeds the top port");
            assertTrue(helper, items.stream().anyMatch(i -> i.stack.is(Items.GOLD_INGOT) && i.beltPosition < 1.0f), "The Chute below feeds the bottom port");
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(running.below(2));
            assertTrue(helper, chest.countItem(Items.DIAMOND) == 2, "Both diamonds go down the lift into the chest, got " + chest.countItem(Items.DIAMOND));
            helper.succeed();
        });
    }

    /** A Funnel that puts items in the block behind it. */
    private static void placeFunnel(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, facing).setValue(FunnelBlock.EXTRACTING, false));
    }

    private static void assertFeeds(GameTestHelper helper, BlockPos bottom, BlockPos funnel, String name) {
        ServerLevel level = helper.getLevel();
        var inventory = ((ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom)).getInventory();
        int before = inventory.getItems().size();
        FunnelBlock.tryInsert(level, funnel, new ItemStack(Items.COAL), false);
        assertTrue(helper, inventory.getItems().size() == before + 1, "The lift takes items from " + name);
    }

    /** Only the entry port takes direct input, and only from cargo that moves into its mouth. */
    private static void assertDirectInput(GameTestHelper helper, BlockPos bottom, int height, int entry, Direction intoMouth) {
        for (int i = 0; i < height; i++) {
            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(helper.getLevel(), bottom.above(i), DirectBeltInputBehaviour.TYPE);
            for (Direction movement : Direction.values()) {
                boolean expected = i == entry && movement == intoMouth;
                assertTrue(helper, input.canInsertFromSide(movement) == expected, "Wrong direct input at segment " + i + " for cargo moving " + movement);
                if (!expected) {
                    ItemStack rest = input.handleInsertion(new TransportedItemStack(new ItemStack(Items.STICK)), movement, false);
                    assertTrue(helper, rest.getCount() == 1, "Segment " + i + " must hand back cargo moving " + movement);
                }
            }
        }
    }

    private static int countDropped(ServerLevel level, BlockPos bottom, net.minecraft.world.item.Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(bottom).inflate(3.0, 6.0, 5.0)).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /** A right click of the player on the side of a block, this many pixels above its floor. */
    private static void clickFace(ServerLevel level, ServerPlayer player, BlockPos pos, Direction face, double height) {
        Vec3 point = Vec3.atBottomCenterOf(pos).add(face.getStepX() * 0.5, height / 16.0, face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, face, pos, false));
    }

    private static void assertJoints(GameTestHelper helper, BlockPos bottom, String when, boolean... joints) {
        for (int i = 0; i < joints.length; i++) {
            BlockState state = helper.getLevel().getBlockState(bottom.above(i));
            assertTrue(helper, state.getValue(ConveyorLiftBlock1201.JOINT) == joints[i], when + ": wrong joint at " + i);
        }
    }

    /** Brackets go on the segments between the ports only, and every casing goes on and comes back. */
    private static void bracketsAndCasings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        BlockPos middle = bottom.above(2);
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 4, Direction.NORTH, Direction.SOUTH);

        ItemStack wooden = new ItemStack(AllBlocks.WOODEN_BRACKET.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, wooden);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, bottom);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, bottom.above(3));
        assertTrue(helper, wooden.getCount() == 2, "A port takes no bracket");
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, middle);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, middle);
        assertTrue(helper, wooden.getCount() == 1, "A segment takes one bracket, a second click does nothing");
        assertTrue(helper, level.getBlockState(middle).getValue(LiftBlockProperties1201.BRACKET) == LiftBlockProperties1201.Bracket.WOODEN, "Wooden Bracket expected");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllBlocks.METAL_BRACKET.get()));
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, middle);
        assertTrue(helper, level.getBlockState(middle).getValue(LiftBlockProperties1201.BRACKET) == LiftBlockProperties1201.Bracket.METAL, "Metal Bracket expected");
        assertTrue(helper, countItem(player, AllBlocks.WOODEN_BRACKET.get().asItem()) == 1, "The Wooden Bracket comes back");

        List<ItemStack> casings = List.of(new ItemStack(AllBlocks.ANDESITE_CASING.get()), new ItemStack(AllBlocks.BRASS_CASING.get()),
                new ItemStack(AllBlocks.COPPER_CASING.get()), new ItemStack(AllBlocks.INDUSTRIAL_IRON_BLOCK.get()),
                new ItemStack(AllBlocks.WEATHERED_IRON_BLOCK.get()), new ItemStack(AllBlocks.RAILWAY_CASING.get()));
        for (int i = 0; i < casings.size(); i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, casings.get(i).copy());
            rightClickBlock(level, player, InteractionHand.MAIN_HAND, middle);
            assertTrue(helper, level.getBlockState(middle).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.values()[i + 1], "Wrong casing for " + casings.get(i));
            assertTrue(helper, i == 0 || countItem(player, casings.get(i - 1).getItem()) == 1, "The casing before comes back");
        }

        // The Wrench takes the bracket off, then the casing
        wrenchBlock(level, player, wrench, middle, false);
        BlockState state = level.getBlockState(middle);
        assertTrue(helper, state.getValue(LiftBlockProperties1201.BRACKET) == LiftBlockProperties1201.Bracket.NONE && state.getValue(LiftBlockProperties1201.CASING).hasCasing(), "The bracket comes off first");
        assertTrue(helper, countItem(player, AllBlocks.METAL_BRACKET.get().asItem()) == 1, "The Metal Bracket comes back");
        wrenchBlock(level, player, wrench, middle, false);
        assertTrue(helper, !level.getBlockState(middle).getValue(LiftBlockProperties1201.CASING).hasCasing(), "Then the casing");

        // Dismantling returns a bracket too
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllBlocks.METAL_BRACKET.get()));
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, middle);
        int before = countItem(player, AllBlocks.METAL_BRACKET.get().asItem());
        wrenchBlock(level, player, wrench, bottom, true);
        assertTrue(helper, countItem(player, AllBlocks.METAL_BRACKET.get().asItem()) == before + 1, "Dismantling returns the bracket");
        helper.succeed();
    }

    private static void casingApplySwapRemove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 3, Direction.NORTH, Direction.SOUTH);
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

        // Copper Casing and Industrial Iron Block work the same way, and breaking the lift returns them
        level.setBlockAndUpdate(mid, level.getBlockState(mid).setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.NONE));
        ItemStack copper = new ItemStack(AllBlocks.COPPER_CASING.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, copper);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.COPPER && copper.isEmpty(), "Expected COPPER casing");
        ItemStack iron = new ItemStack(AllBlocks.INDUSTRIAL_IRON_BLOCK.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, iron);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, mid);
        rightClickBlock(level, player, InteractionHand.MAIN_HAND, bottom);
        assertTrue(helper, level.getBlockState(mid).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.INDUSTRIAL_IRON
                && level.getBlockState(bottom).getValue(LiftBlockProperties1201.CASING) == LiftBlockProperties1201.Casing.INDUSTRIAL_IRON && iron.isEmpty(), "Expected INDUSTRIAL_IRON casing");
        assertTrue(helper, countItem(player, AllBlocks.COPPER_CASING.get().asItem()) == 1, "Old Copper casing should be refunded");
        level.destroyBlock(mid, true, player);
        helper.runAfterDelay(2, () -> {
            int dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(mid).inflate(4)).stream()
                    .filter(e -> e.getItem().is(AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem())).mapToInt(e -> e.getItem().getCount()).sum();
            assertTrue(helper, dropped + countItem(player, AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem()) == 2, "Both Industrial Iron Blocks should return, got " + dropped);
            helper.succeed();
        });
    }

    /** A lift driven at its base. Its top shaft drives a Belt beside it, which drives the exit Belt from its far end. */
    private static BlockPos placeExitLine(ServerLevel level, BlockPos bottom, Direction topFacing) {
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 3, Direction.NORTH, topFacing);
        BlockPos top = bottom.above(2);
        Direction side = topFacing.getClockWise();
        placeHorizontalBelt(level, top.relative(side), top.relative(side).relative(topFacing, 3), side.getAxis());
        placeHorizontalBelt(level, top.relative(topFacing), top.relative(topFacing, 3), side.getAxis());
        placeMotor(level, bottom.east(), Direction.WEST, -64);
        return top;
    }

    private static void assertExitLineRuns(GameTestHelper helper, BlockPos bottom, Direction topFacing) {
        ServerLevel level = helper.getLevel();
        BlockPos top = bottom.above(2);
        assertTrue(helper, level.getBlockEntity(bottom) instanceof ConveyorLiftBlockEntity1201 lift && lift.isMovingUp(), "The lift to " + topFacing + " should stand and move up");
        assertTrue(helper, level.getBlockEntity(top.relative(topFacing)) instanceof BeltBlockEntity belt && belt.getSpeed() != 0.0f
                && belt.getMovementFacing() == topFacing, "The top shaft should pull the exit Belt to " + topFacing);
        ((ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom)).getInventory()
                .tryInsertAtPort(true, new TransportedItemStack(new ItemStack(Items.DIAMOND)), Direction.UP, false);
    }

    private static void assertExitLineDelivered(GameTestHelper helper, BlockPos bottom, Direction topFacing) {
        int delivered = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(bottom.above(2).relative(topFacing, 5)).inflate(1.4, 4.0, 1.4)).stream()
                .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
        assertTrue(helper, delivered == 1, "The cargo should fall off the end of the exit Belt to " + topFacing + ", got " + delivered);
    }

    /** The exit Belt runs away from the lift whichever way the top port faces. */
    private static void topShaftDrivesExitBelt(GameTestHelper helper) {
        BlockPos through = helper.absolutePos(new BlockPos(2, 1, 3));
        BlockPos back = helper.absolutePos(new BlockPos(6, 1, 10));
        BlockPos turned = helper.absolutePos(new BlockPos(9, 1, 3));
        placeExitLine(helper.getLevel(), through, Direction.SOUTH);
        placeExitLine(helper.getLevel(), back, Direction.NORTH);
        placeExitLine(helper.getLevel(), turned, Direction.EAST);
        helper.runAfterDelay(15, () -> {
            assertExitLineRuns(helper, through, Direction.SOUTH);
            assertExitLineRuns(helper, back, Direction.NORTH);
            assertExitLineRuns(helper, turned, Direction.EAST);
        });
        helper.runAfterDelay(150, () -> {
            assertExitLineDelivered(helper, through, Direction.SOUTH);
            assertExitLineDelivered(helper, back, Direction.NORTH);
            assertExitLineDelivered(helper, turned, Direction.EAST);
            helper.succeed();
        });
    }

    /** Earlier versions turned the top shaft the other way. Create breaks blocks that turn against each other when they load. */
    private static void savedLiftGetsNewRotation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 4));
        BlockPos top = placeExitLine(level, bottom, Direction.SOUTH);
        helper.runAfterDelay(15, () -> {
            // The state that such a lift was saved in, together with what its top shaft drives
            for (BlockPos pos : BlockPos.betweenClosed(top.offset(-1, 0, 0), top.offset(0, 0, 3))) {
                if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
                    kinetic.setSpeed(-kinetic.getTheoreticalSpeed());
                }
            }
            ConveyorLiftBlockEntity1201 controller = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
            controller.load(controller.saveWithoutMetadata());
            for (BlockPos pos : BlockPos.betweenClosed(bottom.offset(-1, 0, 0), top.offset(1, 0, 3))) {
                if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
                    kinetic.updateSpeed = true;
                }
            }
        });
        helper.runAfterDelay(45, () -> assertExitLineRuns(helper, bottom, Direction.SOUTH));
        helper.runAfterDelay(180, () -> {
            assertExitLineDelivered(helper, bottom, Direction.SOUTH);
            helper.succeed();
        });
    }

    private static void kineticsRotatedPorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottomA = helper.absolutePos(new BlockPos(4, 1, 4));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottomA, 4, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottomA.east(), Direction.WEST, -64);

        BlockPos bottomB = helper.absolutePos(new BlockPos(8, 1, 4));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottomB, 4, Direction.NORTH, Direction.SOUTH);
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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 4, Direction.NORTH, Direction.EAST);

        BlockPos topDepotPos = top.east();
        level.setBlockAndUpdate(topDepotPos, AllBlocks.DEPOT.getDefaultState());
        BlockPos bottomDepotPos = bottom.north();
        level.setBlockAndUpdate(bottomDepotPos, AllBlocks.DEPOT.getDefaultState());

        BlockPos motorPos = bottom.east();
        placeMotor(level, motorPos, Direction.WEST, -128);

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
            motor.generatedSpeed.setValue(128);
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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -128);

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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bpBottom, 3, Direction.NORTH, Direction.NORTH);
        level.setBlockAndUpdate(bpBottom.above(2).north(), Blocks.STONE.defaultBlockState());
        placeMotor(level, bpBottom.east(), Direction.WEST, -128);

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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 3, Direction.NORTH, Direction.EAST);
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
            assertTrue(helper, !packages.isEmpty(), "Expected PackageEntity ejected out of open top mouth, still in the lift: " + ((ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom)).getInventory().getItemCount());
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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 4, Direction.NORTH, Direction.SOUTH);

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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 3, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -128);

        BlockPos funnelPos = top.east();
        BlockPos chestPos = top.east(2);
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(funnelPos, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, Direction.WEST)
                .setValue(FunnelBlock.EXTRACTING, false));

        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI, 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, lapis);
        clickFace(level, player, bottom, Direction.NORTH, 15);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Manual right-click insert should accept lapis stack");

        BlockPos idleBottom = helper.absolutePos(new BlockPos(10, 1, 5));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, idleBottom, 3, Direction.NORTH, Direction.NORTH);
        ItemStack coal = new ItemStack(Items.COAL, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, coal);
        clickFace(level, player, idleBottom, Direction.NORTH, 15);
        assertTrue(helper, player.getMainHandItem().isEmpty(), "Idle lift should accept manual insert");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        clickFace(level, player, idleBottom, Direction.NORTH, 15);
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
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, 4, Direction.NORTH, Direction.EAST);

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

    private static void enclosedLift(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlatform1201.fakePlayer(helper, false);
        EnclosedConveyorLiftBlock1201 enclosed = LiftPlatform1201.get().enclosedBlock();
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
            assertTrue(helper, level.getBlockEntity(bottom.above(i)) instanceof ConveyorLiftBlockEntity1201, "Block entity missing at " + i);
            assertTrue(helper, state.getValue(EnclosedConveyorLiftBlock1201.HOOD) == (i == 1), "Only the segment above the bottom holds its mouth, index " + i);
        }

        // The Wrench swaps glass for a closed wall, one segment at a time
        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        BlockPos mid = bottom.above(1);
        assertTrue(helper, level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "Starts with glass");
        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, !level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "Wrench closes the window");
        assertTrue(helper, level.getBlockState(mid.above()).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "The next segment keeps its window");
        wrenchBlock(level, player, wrench, mid, false);
        assertTrue(helper, level.getBlockState(mid).getValue(EnclosedConveyorLiftBlock1201.WINDOW), "Wrench opens the window again");

        wrenchBlock(level, player, wrench, mid, true);
        assertTrue(helper, level.getBlockState(bottom).isAir(), "Sneak + Wrench dismantles the enclosed lift");
        assertTrue(helper, countItem(player, enclosed.asItem()) == 1, "The enclosed lift gives its own item back");
        assertTrue(helper, countItem(player, LiftPlatform1201.get().block().asItem()) == 0, "And not the open one");
        helper.succeed();
    }

    /** Cargo must be on a tray whenever it is not standing in a mouth, also while the lift is blocked. */
    private static void cargoRidesTrays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int height = 5;
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, height, Direction.NORTH, Direction.EAST);
        placeMotor(level, bottom.east(), Direction.WEST, -96);
        BlockPos barrier = bottom.above(height - 1).east();
        level.setBlockAndUpdate(barrier, Blocks.STONE.defaultBlockState());

        int[] inserted = {0};
        float[] blockedPhase = {Float.NaN};
        helper.onEachTick(() -> {
            if (!(level.getBlockEntity(bottom) instanceof ConveyorLiftBlockEntity1201 lift)) {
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
            ConveyorLiftBlockEntity1201 lift = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
            assertTrue(helper, inserted[0] == 4, "The lift should have taken 4 items, took " + inserted[0]);
            assertTrue(helper, lift != null && lift.getInventory().getItemCount() == 4, "A blocked lift must keep its cargo");
            blockedPhase[0] = lift.getInventory().trayPhase(1.0f);
        });
        helper.runAfterDelay(120, () -> {
            ConveyorLiftBlockEntity1201 lift = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
            assertTrue(helper, lift != null && lift.getInventory().trayPhase(1.0f) == blockedPhase[0], "Trays must stop with the cargo while the exit is blocked");
            level.setBlockAndUpdate(barrier, Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(170, () -> {
            ConveyorLiftBlockEntity1201 lift = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom);
            assertTrue(helper, lift != null && lift.getInventory().getItemCount() == 0, "All cargo should leave once the exit is free");
            helper.succeed();
        });
    }

    private static void curtainsAndThroughput(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int height = 3;
        int rpm = 128;
        BlockPos bottom = helper.absolutePos(new BlockPos(6, 1, 6));
        ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottom, height, Direction.NORTH, Direction.SOUTH);
        placeMotor(level, bottom.east(), Direction.WEST, -rpm);

        int[] inserted = {0};
        helper.onEachTick(() -> {
            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, bottom, DirectBeltInputBehaviour.TYPE);
            if (helper.getTick() < 12 || input == null || !input.canInsertFromSide(Direction.SOUTH) || input.isOccupied(Direction.SOUTH)) {
                return;
            }
            LiftCurtain curtain = ((ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom)).getInventory().curtain(true);
            int before = curtain.pushes();
            input.handleInsertion(new TransportedItemStack(new ItemStack(Items.COBBLESTONE)), Direction.SOUTH, false);
            assertTrue(helper, curtain.pushes() != before && (curtain.pushes() & 1) == 1, "Cargo going in must push the curtain inwards");
            inserted[0]++;
        });
        helper.runAfterDelay(212, () -> {
            ConveyorLiftInventory1201 inventory = ((ConveyorLiftBlockEntity1201) level.getBlockEntity(bottom)).getInventory();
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
            ConveyorLiftItem1201.placeLift(LiftPlatform1201.get().block(), level, bottoms[i], height,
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
                ConveyorLiftBlockEntity1201 lift = (ConveyorLiftBlockEntity1201) level.getBlockEntity(bottoms[i]);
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
