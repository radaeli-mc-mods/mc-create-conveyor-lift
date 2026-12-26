package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.shared1201.LiftHeadBlock1201;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Forge only finds the items of a block through a block entity. */
public class LiftHeadForgeBlock extends LiftHeadBlock1201 implements EntityBlock {
    public LiftHeadForgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LiftHeadForgeBlockEntity(pos, state);
    }
}
