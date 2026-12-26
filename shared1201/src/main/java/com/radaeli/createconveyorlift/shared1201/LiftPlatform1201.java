package com.radaeli.createconveyorlift.shared1201;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class LiftPlatform1201 {
    private static volatile Bridge bridge;

    private LiftPlatform1201() {
    }

    public static void setBridge(Bridge impl) {
        bridge = impl;
    }

    public static Bridge get() {
        Bridge current = bridge;
        if (current == null) {
            throw new IllegalStateException("LiftPlatform1201 bridge has not been initialized yet");
        }
        return current;
    }

    public interface Bridge {
        ConveyorLiftBlock1201 block();

        EnclosedConveyorLiftBlock1201 enclosedBlock();

        LiftHeadBlock1201 headBlock();

        ConveyorLiftItem1201 item();

        BlockEntityType<? extends ConveyorLiftBlockEntity1201> blockEntityType();

        boolean hasExternalItemStorage(Level level, BlockPos pos, Direction face);
    }
}
