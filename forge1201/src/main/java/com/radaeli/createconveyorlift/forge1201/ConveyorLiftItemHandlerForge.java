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
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null || !segment.isPort()) {
            return ItemStack.EMPTY;
        }
        return controller.getInventory().extractAtPort(segment.isBottomPort(), 64, true);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !segment.isPort()) {
            return stack;
        }
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null || !segment.canAcceptExternalInsert()) {
            return stack;
        }
        Direction fromDir = side != null ? side.getOpposite() : segment.getPortFacing().getOpposite();
        return controller.getInventory().tryInsertAtPort(
                segment.isBottomPort(),
                new TransportedItemStack(stack.copy()),
                fromDir,
                simulate
        );
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0 || !segment.isPort()) {
            return ItemStack.EMPTY;
        }
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null || !segment.canAllowExternalExtract()) {
            return ItemStack.EMPTY;
        }
        return controller.getInventory().extractAtPort(segment.isBottomPort(), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return !stack.isEmpty() && segment.isPort() && segment.canAcceptExternalInsert();
    }
}
