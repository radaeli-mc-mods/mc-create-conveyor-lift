package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

public class ConveyorLiftItemHandlerForge implements IItemHandler {
    private final ConveyorLiftBlockEntity1201 segment;
    private final Direction side;

    public ConveyorLiftItemHandlerForge(ConveyorLiftBlockEntity1201 segment, Direction side) {
        this.segment = segment;
        this.side = side;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return extractItem(slot, 64, true);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (stack.isEmpty() || controller == null) {
            return stack;
        }
        Direction from = side != null ? side.getOpposite() : Direction.DOWN;
        return controller.getInventory().tryInsertAt(segment.getSegmentIndex(), new TransportedItemStack(stack.copy()), from, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        return controller == null ? ItemStack.EMPTY : controller.getInventory().extractAt(segment.getSegmentIndex(), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
