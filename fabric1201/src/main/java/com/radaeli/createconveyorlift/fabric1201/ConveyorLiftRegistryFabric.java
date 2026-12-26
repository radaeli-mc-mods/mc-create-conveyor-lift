package com.radaeli.createconveyorlift.fabric1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import com.radaeli.createconveyorlift.shared1201.EnclosedConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.LiftHeadBlock1201;
import com.radaeli.createconveyorlift.shared1201.LiftPlatform1201;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ConveyorLiftRegistryFabric {
    public static ConveyorLiftBlock1201 CONVEYOR_LIFT_BLOCK;
    public static EnclosedConveyorLiftBlock1201 ENCLOSED_CONVEYOR_LIFT_BLOCK;
    public static LiftHeadBlock1201 LIFT_HEAD_BLOCK;
    public static ConveyorLiftItem1201 CONVEYOR_LIFT_ITEM;
    public static ConveyorLiftItem1201 ENCLOSED_CONVEYOR_LIFT_ITEM;
    public static BlockEntityType<ConveyorLiftBlockEntity1201> CONVEYOR_LIFT_BE;
    public static CreativeModeTab CREATIVE_TAB;

    private ConveyorLiftRegistryFabric() {
    }

    private static BlockBehaviour.Properties liftProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(SoundType.NETHERITE_BLOCK)
                .strength(1.5f, 6.0f)
                .noOcclusion();
    }

    /** It cannot be pushed off its lift and leaves no item of its own. */
    private static BlockBehaviour.Properties headProperties() {
        return liftProperties().noLootTable()
                .pushReaction(PushReaction.BLOCK)
                // Packages leave the mouth right below it and would be crushed otherwise.
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    public static void register() {
        ResourceLocation liftId = new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "conveyor_lift");
        ResourceLocation enclosedLiftId = new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "enclosed_conveyor_lift");

        CONVEYOR_LIFT_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                liftId,
                new ConveyorLiftBlock1201(liftProperties())
        );

        ENCLOSED_CONVEYOR_LIFT_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                enclosedLiftId,
                new EnclosedConveyorLiftBlock1201(liftProperties())
        );

        LIFT_HEAD_BLOCK = Registry.register(
                BuiltInRegistries.BLOCK,
                new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "lift_head"),
                new LiftHeadBlock1201(headProperties())
        );

        CONVEYOR_LIFT_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                liftId,
                new ConveyorLiftItem1201(CONVEYOR_LIFT_BLOCK, new Item.Properties())
        );

        ENCLOSED_CONVEYOR_LIFT_ITEM = Registry.register(
                BuiltInRegistries.ITEM,
                enclosedLiftId,
                new ConveyorLiftItem1201(ENCLOSED_CONVEYOR_LIFT_BLOCK, new Item.Properties())
        );

        CONVEYOR_LIFT_BE = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                liftId,
                FabricBlockEntityTypeBuilder.create(
                        (pos, state) -> new ConveyorLiftBlockEntity1201(CONVEYOR_LIFT_BE, pos, state),
                        CONVEYOR_LIFT_BLOCK,
                        ENCLOSED_CONVEYOR_LIFT_BLOCK
                ).build()
        );

        CREATIVE_TAB = Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                new ResourceLocation(CreateConveyorLiftCommon.MOD_ID, "main"),
                FabricItemGroup.builder()
                        .title(Component.translatable("itemGroup.create_conveyor_lift"))
                        .icon(() -> new ItemStack(CONVEYOR_LIFT_ITEM))
                        .displayItems((params, output) -> {
                            output.accept(CONVEYOR_LIFT_ITEM);
                            output.accept(ENCLOSED_CONVEYOR_LIFT_ITEM);
                        })
                        .build()
        );

        ItemStorage.SIDED.registerForBlockEntity(
                (be, side) -> new ConveyorLiftItemStorageFabric(be, side),
                CONVEYOR_LIFT_BE
        );
        ItemStorage.SIDED.registerForBlocks(
                (level, pos, state, be, side) ->
                        level.getBlockEntity(pos.below()) instanceof ConveyorLiftBlockEntity1201 lift ? new ConveyorLiftItemStorageFabric(lift, side) : null,
                LIFT_HEAD_BLOCK
        );

        LiftPlatform1201.setBridge(new LiftPlatform1201.Bridge() {
            @Override
            public ConveyorLiftBlock1201 block() {
                return CONVEYOR_LIFT_BLOCK;
            }

            @Override
            public EnclosedConveyorLiftBlock1201 enclosedBlock() {
                return ENCLOSED_CONVEYOR_LIFT_BLOCK;
            }

            @Override
            public LiftHeadBlock1201 headBlock() {
                return LIFT_HEAD_BLOCK;
            }

            @Override
            public ConveyorLiftItem1201 item() {
                return CONVEYOR_LIFT_ITEM;
            }

            @Override
            public BlockEntityType<? extends ConveyorLiftBlockEntity1201> blockEntityType() {
                return CONVEYOR_LIFT_BE;
            }

            @Override
            public boolean hasExternalItemStorage(Level level, BlockPos pos, Direction face) {
                return ItemStorage.SIDED.find(level, pos, face) != null;
            }
        });
    }
}
