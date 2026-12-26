package com.radaeli.createconveyorlift.neoforge;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ConveyorLiftRegistry {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateConveyorLiftCommon.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateConveyorLiftCommon.MOD_ID);

    public static final DeferredBlock<ConveyorLiftBlock> CONVEYOR_LIFT_BLOCK = BLOCKS.register(
            "conveyor_lift",
            () -> new ConveyorLiftBlock(liftProperties())
    );

    public static final DeferredBlock<EnclosedConveyorLiftBlock> ENCLOSED_CONVEYOR_LIFT_BLOCK = BLOCKS.register(
            "enclosed_conveyor_lift",
            () -> new EnclosedConveyorLiftBlock(liftProperties())
    );

    public static final DeferredBlock<LiftHeadBlock> LIFT_HEAD_BLOCK = BLOCKS.register(
            "lift_head",
            () -> new LiftHeadBlock(headProperties())
    );

    public static final DeferredItem<ConveyorLiftItem> CONVEYOR_LIFT_ITEM = ITEMS.register(
            "conveyor_lift",
            () -> new ConveyorLiftItem(CONVEYOR_LIFT_BLOCK.get(), new Item.Properties())
    );

    public static final DeferredItem<ConveyorLiftItem> ENCLOSED_CONVEYOR_LIFT_ITEM = ITEMS.register(
            "enclosed_conveyor_lift",
            () -> new ConveyorLiftItem(ENCLOSED_CONVEYOR_LIFT_BLOCK.get(), new Item.Properties())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConveyorLiftBlockEntity>> CONVEYOR_LIFT_BE =
            BLOCK_ENTITIES.register(
                    "conveyor_lift",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new ConveyorLiftBlockEntity(ConveyorLiftRegistry.CONVEYOR_LIFT_BE.get(), pos, state),
                            CONVEYOR_LIFT_BLOCK.get(),
                            ENCLOSED_CONVEYOR_LIFT_BLOCK.get()
                    ).build(null)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> START_POS_COMPONENT =
            DATA_COMPONENTS.registerComponentType(
                    "start_pos",
                    builder -> builder.persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Direction>> START_FACING_COMPONENT =
            DATA_COMPONENTS.registerComponentType(
                    "start_facing",
                    builder -> builder.persistent(Direction.CODEC).networkSynchronized(Direction.STREAM_CODEC)
            );

    /** Only present once the player has turned the second end. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Direction>> END_FACING_COMPONENT =
            DATA_COMPONENTS.registerComponentType(
                    "end_facing",
                    builder -> builder.persistent(Direction.CODEC).networkSynchronized(Direction.STREAM_CODEC)
            );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = CREATIVE_TABS.register(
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

    private ConveyorLiftRegistry() {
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
        DATA_COMPONENTS.register(modBus);
        CREATIVE_TABS.register(modBus);
        modBus.addListener(ConveyorLiftRegistry::registerCapabilities);
        modBus.addListener(TurnPortPayload::register);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                CONVEYOR_LIFT_BE.get(),
                ConveyorLiftItemHandler::new
        );
        event.registerBlock(
                Capabilities.ItemHandler.BLOCK,
                (level, pos, state, be, side) ->
                        level.getBlockEntity(pos.below()) instanceof ConveyorLiftBlockEntity lift ? new ConveyorLiftItemHandler(lift, side) : null,
                LIFT_HEAD_BLOCK.get()
        );
    }
}
