package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import com.radaeli.createconveyorlift.shared1201.EnclosedConveyorLiftBlock1201;
import com.radaeli.createconveyorlift.shared1201.LiftHeadBlock1201;
import com.radaeli.createconveyorlift.shared1201.LiftPlatform1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ConveyorLiftRegistryForge {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateConveyorLiftCommon.MOD_ID);

    public static final RegistryObject<ConveyorLiftBlock1201> CONVEYOR_LIFT_BLOCK = BLOCKS.register(
            "conveyor_lift",
            () -> new ConveyorLiftBlock1201(liftProperties())
    );

    public static final RegistryObject<EnclosedConveyorLiftBlock1201> ENCLOSED_CONVEYOR_LIFT_BLOCK = BLOCKS.register(
            "enclosed_conveyor_lift",
            () -> new EnclosedConveyorLiftBlock1201(liftProperties())
    );

    public static final RegistryObject<LiftHeadForgeBlock> LIFT_HEAD_BLOCK = BLOCKS.register(
            "lift_head",
            () -> new LiftHeadForgeBlock(headProperties())
    );

    public static final RegistryObject<ConveyorLiftItem1201> CONVEYOR_LIFT_ITEM = ITEMS.register(
            "conveyor_lift",
            () -> new ConveyorLiftItem1201(CONVEYOR_LIFT_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<ConveyorLiftItem1201> ENCLOSED_CONVEYOR_LIFT_ITEM = ITEMS.register(
            "enclosed_conveyor_lift",
            () -> new ConveyorLiftItem1201(ENCLOSED_CONVEYOR_LIFT_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<BlockEntityType<ConveyorLiftBlockEntity1201>> CONVEYOR_LIFT_BE =
            BLOCK_ENTITIES.register(
                    "conveyor_lift",
                    () -> BlockEntityType.Builder.<ConveyorLiftBlockEntity1201>of(
                            (pos, state) -> new ConveyorLiftForgeBlockEntity(ConveyorLiftRegistryForge.CONVEYOR_LIFT_BE.get(), pos, state),
                            CONVEYOR_LIFT_BLOCK.get(),
                            ENCLOSED_CONVEYOR_LIFT_BLOCK.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<LiftHeadForgeBlockEntity>> LIFT_HEAD_BE = BLOCK_ENTITIES.register(
            "lift_head",
            () -> BlockEntityType.Builder.of(LiftHeadForgeBlockEntity::new, LIFT_HEAD_BLOCK.get()).build(null)
    );

    public static final RegistryObject<CreativeModeTab> CREATIVE_TAB = CREATIVE_TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_conveyor_lift"))
                    .icon(() -> new ItemStack(CONVEYOR_LIFT_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(CONVEYOR_LIFT_ITEM.get());
                        output.accept(ENCLOSED_CONVEYOR_LIFT_ITEM.get());
                    })
                    .build()
    );

    private ConveyorLiftRegistryForge() {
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

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_TABS.register(modBus);
        LiftPlatform1201.setBridge(new LiftPlatform1201.Bridge() {
            @Override
            public ConveyorLiftBlock1201 block() {
                return CONVEYOR_LIFT_BLOCK.get();
            }

            @Override
            public EnclosedConveyorLiftBlock1201 enclosedBlock() {
                return ENCLOSED_CONVEYOR_LIFT_BLOCK.get();
            }

            @Override
            public LiftHeadBlock1201 headBlock() {
                return LIFT_HEAD_BLOCK.get();
            }

            @Override
            public ConveyorLiftItem1201 item() {
                return CONVEYOR_LIFT_ITEM.get();
            }

            @Override
            public BlockEntityType<? extends ConveyorLiftBlockEntity1201> blockEntityType() {
                return CONVEYOR_LIFT_BE.get();
            }

            @Override
            public boolean hasExternalItemStorage(Level level, BlockPos pos, Direction face) {
                BlockEntity be = level.getBlockEntity(pos);
                return be != null && be.getCapability(ForgeCapabilities.ITEM_HANDLER, face).isPresent();
            }
        });
    }
}
