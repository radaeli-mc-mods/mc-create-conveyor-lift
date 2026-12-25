package com.radaeli.createconveyorlift.shared1201.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftInventory1201;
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
public class ConveyorLiftRenderer1201 extends SafeBlockEntityRenderer<ConveyorLiftBlockEntity1201> {
    /** Create draws items on belts and depots from a point this far above the surface. */
    private static final double ITEM_ORIGIN = 2.0 / 16.0;

    public ConveyorLiftRenderer1201(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(ConveyorLiftBlockEntity1201 be) {
        return be.isController();
    }

    @Override
    protected void renderSafe(ConveyorLiftBlockEntity1201 be, float partialTicks, PoseStack ms,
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

    private static void renderPort(ConveyorLiftBlockEntity1201 be, float partialTicks, PoseStack ms,
                                   MultiBufferSource buffer, int light) {
        BlockState state = be.getBlockState();
        VertexConsumer consumer = buffer.getBuffer(RenderType.solid());
        Direction.Axis axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
        float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);
        for (Direction side : Iterate.directionsInAxis(axis)) {
            KineticBlockEntityRenderer.kineticRotationTransform(
                    CachedBuffers.partialFacing(ConveyorLiftPartials1201.SHAFT_STUB, state, side), be, axis, angle, light
            ).renderInto(ms, consumer);
        }

        LiftCurtain curtain = be.getInventory().curtain(be.isBottomPort());
        for (int i = 0; i < ConveyorLiftCircuit.FLAP_COUNT; i++) {
            ms.pushPose();
            ConveyorLiftPoses1201.flap(TransformStack.of(ms), be.getPortFacing(), i,
                    ConveyorLiftPoses1201.flapAngle(curtain, i, partialTicks));
            CachedBuffers.partial(ConveyorLiftPartials1201.FLAP, state).light(light).renderInto(ms, consumer);
            ms.popPose();
        }
    }

    private static void renderTrays(ConveyorLiftBlockEntity1201 be, float partialTicks, PoseStack ms, MultiBufferSource buffer) {
        int height = be.getLiftHeight();
        float phase = be.getInventory().trayPhase(partialTicks);
        VertexConsumer consumer = buffer.getBuffer(RenderType.solid());
        for (int i = 0; i < ConveyorLiftCircuit.trayCount(height); i++) {
            ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(phase + i, height);
            ms.pushPose();
            ConveyorLiftPoses1201.tray(TransformStack.of(ms), be.getPortFacing(), pose);
            CachedBuffers.partial(ConveyorLiftPartials1201.SHELF, be.getBlockState())
                    .light(lightAt(be, pose.y(), height))
                    .renderInto(ms, consumer);
            ms.popPose();
        }
    }

    private static void renderCargo(ConveyorLiftBlockEntity1201 be, float partialTicks, PoseStack ms,
                                    MultiBufferSource buffer, int overlay) {
        ConveyorLiftInventory1201 inventory = be.getInventory();
        int height = be.getLiftHeight();
        for (TransportedItemStack transported : inventory.getItems()) {
            if (transported.stack.isEmpty()) {
                continue;
            }
            Vec3 position = inventory.cargoPosition(transported, partialTicks).add(0.0, ITEM_ORIGIN, 0.0);
            ms.pushPose();
            ms.translate(position.x, position.y, position.z);
            DepotRenderer.renderItem(be.getLevel(), ms, buffer, lightAt(be, (float) position.y, height), overlay, transported.stack,
                    transported.angle, null, Vec3.atLowerCornerOf(be.getBlockPos()).add(position), false);
            ms.popPose();
        }
    }

    private static int lightAt(ConveyorLiftBlockEntity1201 be, float y, int height) {
        BlockPos pos = be.getBlockPos().above(Mth.clamp(Mth.floor(y), 0, height - 1));
        return LevelRenderer.getLightColor(be.getLevel(), pos);
    }
}
