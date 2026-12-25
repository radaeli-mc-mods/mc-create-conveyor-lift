package com.radaeli.createconveyorlift.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftBlockEntity;
import com.radaeli.createconveyorlift.neoforge.ConveyorLiftInventory;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the cargo, and everything else that moves when Flywheel is off. */
public class ConveyorLiftRenderer extends SafeBlockEntityRenderer<ConveyorLiftBlockEntity> {
    /** Create draws items on belts and depots from a point this far above the surface. */
    private static final double ITEM_ORIGIN = 2.0 / 16.0;

    public ConveyorLiftRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(ConveyorLiftBlockEntity be) {
        return be.isController();
    }

    @Override
    protected void renderSafe(ConveyorLiftBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        if (!VisualizationManager.supportsVisualization(level)) {
            if (be.isPort()) {
                renderPort(be, partialTicks, ms, buffer, light);
            }
            if (be.isController()) {
                renderTrays(be, partialTicks, ms, buffer);
            }
        }
        if (be.isController()) {
            renderCargo(be, partialTicks, ms, buffer, overlay);
        }
    }

    private static void renderPort(ConveyorLiftBlockEntity be, float partialTicks, PoseStack ms,
                                   MultiBufferSource buffer, int light) {
        BlockState state = be.getBlockState();
        VertexConsumer consumer = buffer.getBuffer(RenderType.solid());
        Direction.Axis axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
        for (Direction side : Iterate.directionsInAxis(axis)) {
            KineticBlockEntityRenderer.kineticRotationTransform(
                    CachedBuffers.partialFacing(ConveyorLiftPartials.SHAFT_STUB, state, side), be, axis, angle, light
            ).renderInto(ms, consumer);
        }

        LiftCurtain curtain = be.getInventory().curtain(be.isBottomPort());
        for (int i = 0; i < ConveyorLiftCircuit.FLAP_COUNT; i++) {
            ms.pushPose();
            ConveyorLiftPoses.flap(TransformStack.of(ms), be.getPortFacing(), i,
                    ConveyorLiftPoses.flapAngle(curtain, i, partialTicks));
            CachedBuffers.partial(ConveyorLiftPartials.FLAP, state).light(light).renderInto(ms, consumer);
            ms.popPose();
        }
    }

    private static void renderTrays(ConveyorLiftBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer) {
        int height = be.getLiftHeight();
        float phase = be.getInventory().trayPhase(partialTicks);
        VertexConsumer consumer = buffer.getBuffer(RenderType.solid());
        for (int i = 0; i < ConveyorLiftCircuit.trayCount(height); i++) {
            ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(phase + i, height);
            ms.pushPose();
            ConveyorLiftPoses.tray(TransformStack.of(ms), be.getPortFacing(), pose);
            CachedBuffers.partial(ConveyorLiftPartials.SHELF, be.getBlockState())
                    .light(lightAt(be, pose.y(), height))
                    .renderInto(ms, consumer);
            ms.popPose();
        }
    }

    private static void renderCargo(ConveyorLiftBlockEntity be, float partialTicks, PoseStack ms,
                                    MultiBufferSource buffer, int overlay) {
        ConveyorLiftInventory inventory = be.getInventory();
        int height = be.getLiftHeight();
        for (TransportedItemStack transported : inventory.getItems()) {
            if (transported.stack.isEmpty()) {
                continue;
            }
            Vec3 position = inventory.cargoPosition(transported, partialTicks).add(0.0, ITEM_ORIGIN, 0.0);
            ms.pushPose();
            ms.translate(position.x, position.y, position.z);
            DepotRenderer.renderItem(ms, buffer, lightAt(be, (float) position.y, height), overlay, transported.stack,
                    transported.angle, null, Vec3.atLowerCornerOf(be.getBlockPos()).add(position), false);
            ms.popPose();
        }
    }

    private static int lightAt(ConveyorLiftBlockEntity be, float y, int height) {
        BlockPos pos = be.getBlockPos().above(Mth.clamp(Mth.floor(y), 0, height - 1));
        return LevelRenderer.getLightColor(be.getLevel(), pos);
    }
}
