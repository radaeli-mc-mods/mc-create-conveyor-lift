package com.radaeli.createconveyorlift.fabric1201;

import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import java.util.Collections;
import java.util.Iterator;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings("UnstableApiUsage")
public class ConveyorLiftItemStorageFabric implements Storage<ItemVariant> {
    private final ConveyorLiftBlockEntity1201 segment;
    private final Direction side;

    public ConveyorLiftItemStorageFabric(ConveyorLiftBlockEntity1201 segment, Direction side) {
        this.segment = segment;
        this.side = side;
    }

    @Override
    public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0 || !segment.isPort() || !segment.canAcceptExternalInsert()) {
            return 0;
        }
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null) {
            return 0;
        }
        int insertCount = (int) Math.min(maxAmount, resource.toStack().getMaxStackSize());
        if (insertCount <= 0) {
            return 0;
        }
        ItemStack stack = resource.toStack(insertCount);
        Direction fromDir = side != null ? side.getOpposite() : segment.getPortFacing().getOpposite();
        ItemStack simRemainder = controller.getInventory().tryInsertAtPort(
                segment.isBottomPort(),
                new TransportedItemStack(stack),
                fromDir,
                true
        );
        int accepted = insertCount - simRemainder.getCount();
        if (accepted <= 0) {
            return 0;
        }

        ItemStack commitStack = resource.toStack(accepted);
        new CommitOnlyParticipant(() -> controller.getInventory().tryInsertAtPort(
                segment.isBottomPort(),
                new TransportedItemStack(commitStack),
                fromDir,
                false
        )).updateSnapshots(transaction);
        return accepted;
    }

    @Override
    public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || maxAmount <= 0 || !segment.isPort() || !segment.canAllowExternalExtract()) {
            return 0;
        }
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null) {
            return 0;
        }
        ItemStack preview = controller.getInventory().extractAtPort(segment.isBottomPort(), (int) Math.min(maxAmount, 64), true);
        if (preview.isEmpty() || !resource.matches(preview)) {
            return 0;
        }
        int take = preview.getCount();
        new CommitOnlyParticipant(() -> controller.getInventory().extractAtPort(segment.isBottomPort(), take, false))
                .updateSnapshots(transaction);
        return take;
    }

    @Override
    public Iterator<StorageView<ItemVariant>> iterator() {
        ConveyorLiftBlockEntity1201 controller = segment.getControllerBE();
        if (controller == null || !segment.isPort()) {
            return Collections.emptyIterator();
        }
        ItemStack preview = controller.getInventory().extractAtPort(segment.isBottomPort(), 64, true);
        if (preview.isEmpty()) {
            return Collections.emptyIterator();
        }
        ItemVariant variant = ItemVariant.of(preview);
        int count = preview.getCount();
        StorageView<ItemVariant> view = new StorageView<>() {
            @Override
            public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                return ConveyorLiftItemStorageFabric.this.extract(resource, maxAmount, transaction);
            }

            @Override
            public boolean isResourceBlank() {
                return variant.isBlank();
            }

            @Override
            public ItemVariant getResource() {
                return variant;
            }

            @Override
            public long getAmount() {
                return count;
            }

            @Override
            public long getCapacity() {
                return variant.toStack().getMaxStackSize();
            }
        };
        return Collections.singletonList(view).iterator();
    }

    private static final class CommitOnlyParticipant extends SnapshotParticipant<Boolean> {
        private final Runnable onCommit;

        private CommitOnlyParticipant(Runnable onCommit) {
            this.onCommit = onCommit;
        }

        @Override
        protected Boolean createSnapshot() {
            return Boolean.TRUE;
        }

        @Override
        protected void readSnapshot(Boolean snapshot) {
            // Nothing mutated before final commit.
        }

        @Override
        protected void onFinalCommit() {
            onCommit.run();
        }
    }
}
