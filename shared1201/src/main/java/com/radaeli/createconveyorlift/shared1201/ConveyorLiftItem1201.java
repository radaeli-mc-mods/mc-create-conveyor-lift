package com.radaeli.createconveyorlift.shared1201;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class ConveyorLiftItem1201 extends BlockItem {
    private static final String TAG_ANCHOR = "CreateConveyorLiftAnchor";
    private static final String TAG_START_POS = "StartPos";
    private static final String TAG_START_FACING = "StartFacing";

    public ConveyorLiftItem1201(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && hasPendingStart(stack)) {
            if (!level.isClientSide) {
                clearPendingStart(stack);
                player.displayClientMessage(
                        Component.translatable("create_conveyor_lift.placement.cancelled").withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();
        Direction clickedFace = context.getClickedFace();

        if (player != null && player.isShiftKeyDown() && hasPendingStart(stack)) {
            if (!level.isClientSide) {
                clearPendingStart(stack);
                player.displayClientMessage(
                        Component.translatable("create_conveyor_lift.placement.cancelled").withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        BlockState clickedState = level.getBlockState(clickedPos);
        BlockPos targetPos = clickedState.canBeReplaced() ? clickedPos : clickedPos.relative(clickedFace);
        Direction portFacing = resolvePortFacing(level, clickedPos, clickedFace, player);

        if (!hasPendingStart(stack)) {
            if (!level.getBlockState(targetPos).canBeReplaced()) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                setPendingStart(stack, targetPos, portFacing);
                if (player != null) {
                    player.displayClientMessage(
                            Component.translatable("create_conveyor_lift.placement.first_set").withStyle(ChatFormatting.GOLD),
                            true
                    );
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        BlockPos startPos = getPendingStartPos(stack);
        Direction startFacing = getPendingStartFacing(stack);

        ConveyorLiftMath.ColumnSpan span = ConveyorLiftMath.validateSpan(
                startPos.getX(), startPos.getY(), startPos.getZ(),
                targetPos.getX(), targetPos.getY(), targetPos.getZ(),
                ConveyorLiftConfigValues.maxHeight()
        );

        if (!span.valid()) {
            if (!level.isClientSide && player != null) {
                Component msg = "create_conveyor_lift.placement.too_tall".equals(span.errorKey())
                        ? Component.translatable(span.errorKey(), ConveyorLiftConfigValues.maxHeight())
                        : Component.translatable(span.errorKey());
                player.displayClientMessage(msg.copy().withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }

        BlockPos bottomPos = new BlockPos(span.x(), span.bottomY(), span.z());
        if (!isColumnClear(level, bottomPos, span.height())) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(
                        Component.translatable("create_conveyor_lift.placement.obstructed").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return InteractionResult.FAIL;
        }

        Direction bottomFacing = span.placedUpward() ? startFacing : portFacing;
        Direction topFacing = span.placedUpward() ? portFacing : startFacing;

        if (!level.isClientSide) {
            placeLift(level, bottomPos, span.height(), bottomFacing, topFacing);
            clearPendingStart(stack);
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
            level.playSound(null, bottomPos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static boolean isColumnClear(Level level, BlockPos bottomPos, int height) {
        for (int i = 0; i < height; i++) {
            if (!level.getBlockState(bottomPos.above(i)).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    public static void placeLift(Level level, BlockPos bottomPos, int height, Direction bottomFacing, Direction topFacing) {
        BlockState base = LiftPlatform1201.get().block().defaultBlockState()
                .setValue(ConveyorLiftBlock1201.WINDOW, true)
                .setValue(LiftBlockProperties1201.CASING, LiftBlockProperties1201.Casing.NONE);

        for (int i = 0; i < height; i++) {
            BlockPos segPos = bottomPos.above(i);
            LiftBlockProperties1201.Part part;
            Direction segFacing;
            if (i == 0) {
                part = LiftBlockProperties1201.Part.BOTTOM;
                segFacing = bottomFacing;
            } else if (i == height - 1) {
                part = LiftBlockProperties1201.Part.TOP;
                segFacing = topFacing;
            } else {
                part = LiftBlockProperties1201.Part.MIDDLE;
                segFacing = bottomFacing;
            }
            BlockState segState = base
                    .setValue(LiftBlockProperties1201.PART, part)
                    .setValue(ConveyorLiftBlock1201.FACING, segFacing);
            level.setBlock(segPos, segState, Block.UPDATE_ALL);
        }
        ConveyorLiftBlock1201.initLift(level, bottomPos, height);
    }

    public static Direction resolvePortFacing(Level level, BlockPos clickedPos, Direction clickedFace, Player player) {
        if (clickedFace.getAxis().isHorizontal() && isLogisticsBlock(level, clickedPos, clickedFace)) {
            return clickedFace.getOpposite();
        }
        if (player != null) {
            return player.getDirection().getOpposite();
        }
        return Direction.NORTH;
    }

    private static boolean isLogisticsBlock(Level level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (AbstractFunnelBlock.isFunnel(state)) {
            return true;
        }
        if (BlockEntityBehaviour.get(level, pos, DirectBeltInputBehaviour.TYPE) != null) {
            return true;
        }
        return LiftPlatform1201.get().hasExternalItemStorage(level, pos, face);
    }

    public static boolean hasPendingStart(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_ANCHOR);
    }

    public static BlockPos getPendingStartPos(ItemStack stack) {
        CompoundTag anchor = stack.getOrCreateTag().getCompound(TAG_ANCHOR);
        return NbtUtils.readBlockPos(anchor.getCompound(TAG_START_POS));
    }

    public static Direction getPendingStartFacing(ItemStack stack) {
        CompoundTag anchor = stack.getOrCreateTag().getCompound(TAG_ANCHOR);
        Direction dir = Direction.byName(anchor.getString(TAG_START_FACING));
        return dir != null && dir.getAxis().isHorizontal() ? dir : Direction.NORTH;
    }

    public static void setPendingStart(ItemStack stack, BlockPos pos, Direction facing) {
        CompoundTag anchor = new CompoundTag();
        anchor.put(TAG_START_POS, NbtUtils.writeBlockPos(pos));
        anchor.putString(TAG_START_FACING, facing.getName());
        stack.getOrCreateTag().put(TAG_ANCHOR, anchor);
    }

    public static void clearPendingStart(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_ANCHOR);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
    }
}
