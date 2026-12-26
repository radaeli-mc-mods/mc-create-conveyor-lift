package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

public class ConveyorLiftForgeBlockEntity extends ConveyorLiftBlockEntity1201 {
    /** By side. Funnels and Chutes keep these until they are invalidated. */
    private final Map<Direction, LazyOptional<IItemHandler>> handlers = new HashMap<>();

    public ConveyorLiftForgeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved()) {
            return handlers.computeIfAbsent(side, key -> LazyOptional.of(() -> new ConveyorLiftItemHandlerForge(this, key))).cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        List.copyOf(handlers.values()).forEach(LazyOptional::invalidate);
        handlers.clear();
    }
}
