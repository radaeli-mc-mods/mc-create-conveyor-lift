package com.radaeli.createconveyorlift.neoforge;

import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.item.ItemHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The upper half of a lift's head, in the block above its top segment. The lift draws it. This block makes it solid
 * and passes everything that players do to it on to the lift, and the items that come from above.
 */
public class LiftHeadBlock extends Block implements IWrenchable, SpecialBlockItemRequirement {
    public LiftHeadBlock(Properties properties) {
        super(properties);
    }

    /** Fills the block above a lift, unless something else stands there already. */
    static void place(Level level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.canBeReplaced() && isTop(level.getBlockState(pos.below()))) {
            level.setBlock(pos, ConveyorLiftRegistry.LIFT_HEAD_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static boolean isTop(BlockState state) {
        return state.getBlock() instanceof ConveyorLiftBlock
                && state.getValue(LiftBlockProperties.PART) == LiftBlockProperties.Part.TOP;
    }

    /** The item access of a block without a block entity is not refreshed on its own. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        level.invalidateCapabilities(pos);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** The outline is that of the whole head, whichever half of it the player looks at. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState below = level.getBlockState(pos.below());
        return isTop(below) ? below.getShape(level, pos.below(), context).move(0.0, -1.0, 0.0) : Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** The lift draws its faces in this block, so it must not darken them. */
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    /** What falls on the head goes into the top mouth, like on a Belt. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter getter, Entity entity) {
        super.updateEntityAfterFallOn(getter, entity);
        Level level = entity.level();
        ItemStack stack = level.isClientSide || !entity.isAlive() ? ItemStack.EMPTY : ItemHelper.fromItemEntity(entity);
        BlockPos head = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
        if (stack.isEmpty() || !(level.getBlockEntity(head.below()) instanceof ConveyorLiftBlockEntity lift)) {
            return;
        }
        ItemStack rest = lift.getInventory().tryInsertAt(lift.getSegmentIndex(), new TransportedItemStack(stack.copy()), Direction.DOWN, false);
        if (rest.isEmpty()) {
            entity.discard();
        } else if (entity instanceof ItemEntity item) {
            item.setItem(rest);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !isTop(neighborState) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return level.getBlockState(pos.below()).useItemOn(stack, level, player, hand, hit.withPosition(pos.below()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return level.getBlockState(pos.below()).useWithoutItem(level, player, hit.withPosition(pos.below()));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        BlockState lift = context.getLevel().getBlockState(context.getClickedPos().below());
        return lift.getBlock() instanceof ConveyorLiftBlock block
                ? block.onWrenched(lift, ConveyorLiftBlock.below(context)) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockState lift = context.getLevel().getBlockState(context.getClickedPos().below());
        return lift.getBlock() instanceof ConveyorLiftBlock block
                ? block.onSneakWrenched(lift, ConveyorLiftBlock.below(context)) : InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState lift = level.getBlockState(pos.below());
        if (lift.getBlock() instanceof ConveyorLiftBlock block) {
            block.playerWillDestroy(level, pos.below(), lift, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !newState.is(this)) {
            ConveyorLiftBlock.onHeadRemoved(level, pos.below());
        }
        super.onRemove(state, level, pos, newState, isMoving);
        level.invalidateCapabilities(pos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(level.getBlockState(pos.below()).getBlock());
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        return ItemRequirement.NONE;
    }
}
