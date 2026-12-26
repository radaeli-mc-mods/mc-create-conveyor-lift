package com.radaeli.createconveyorlift.forge1201;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/** Hands the top segment of the lift below to whatever touches the head. It keeps nothing itself. */
public class LiftHeadForgeBlockEntity extends BlockEntity {
    public LiftHeadForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ConveyorLiftRegistryForge.LIFT_HEAD_BE.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && level != null
                && level.getBlockEntity(worldPosition.below()) instanceof ConveyorLiftForgeBlockEntity lift) {
            return lift.getCapability(cap, side);
        }
        return super.getCapability(cap, side);
    }
}
