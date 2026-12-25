package com.radaeli.createconveyorlift.shared1201.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import java.util.List;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;

public class ConveyorLiftRenderer1201 extends SafeBlockEntityRenderer<ConveyorLiftBlockEntity1201> {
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
            renderFallbackShaftAndShelves(be, ms, buffer, light);
        }

        if (be.isController()) {
            renderTransportedItems(be, partialTicks, ms, buffer, overlay);
        }
    }

    private void renderFallbackShaftAndShelves(ConveyorLiftBlockEntity1201 be, PoseStack ms,
                                               MultiBufferSource buffer, int light) {
        if (be.isPort()) {
            Direction.Axis axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
            SuperByteBuffer shaftBuf = CachedBuffers.block(KineticBlockEntityRenderer.shaft(axis));
            KineticBlockEntityRenderer.renderRotatingBuffer(
                    be,
                    shaftBuf,
                    ms,
                    buffer.getBuffer(RenderType.solid()),
                    light
            );
        }

        if (!be.isController()) {
            return;
        }

        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, be.getLiftHeight());
        int count = Math.max(2, Math.round(height / ConveyorLiftConfigValues.SHELF_SPACING));
        float speed = be.getLiftMovementSpeed();
        float scrollDistance = speed * AnimationTickHolder.getRenderTime(be.getLevel());
        float yAngleDeg = horizontalFacingAngleDeg(be.getPortFacing());

        for (int i = 0; i < count; i++) {
            float yPos = ConveyorLiftMath.wrappedShelfPosition(i, ConveyorLiftConfigValues.SHELF_SPACING, scrollDistance, height);
            float foldDeg = ConveyorLiftMath.shelfFoldAngleDegrees(yPos, height);
            BlockPos samplePos = be.getBlockPos().above(Mth.clamp((int) yPos, 0, height - 1));
            int segLight = LevelRenderer.getLightColor(be.getLevel(), samplePos);

            ms.pushPose();
            ms.translate(0.0, yPos - 0.5, 0.0);
            ms.translate(0.5, 0.5, 0.5);
            ms.mulPose(Axis.YP.rotationDegrees(yAngleDeg));
            ms.translate(-0.5, -0.5, -0.5);
            ms.translate(0.5, 0.5, 0.75);
            ms.mulPose(Axis.XP.rotationDegrees(foldDeg));
            ms.translate(-0.5, -0.5, -0.75);

            CachedBuffers.partial(ConveyorLiftPartials1201.SHELF, be.getBlockState())
                    .light(segLight)
                    .renderInto(ms, buffer.getBuffer(RenderType.solid()));
            ms.popPose();
        }
    }

    private void renderTransportedItems(ConveyorLiftBlockEntity1201 controller, float partialTicks, PoseStack ms,
                                        MultiBufferSource buffer, int overlay) {
        List<TransportedItemStack> items = controller.getInventory().getItems();
        if (items.isEmpty()) {
            return;
        }
        Level level = controller.getLevel();
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, controller.getLiftHeight());
        float facingDeg = horizontalFacingAngleDeg(controller.getPortFacing());

        for (TransportedItemStack transported : items) {
            if (transported.stack.isEmpty()) {
                continue;
            }
            float yPos = Mth.lerp(partialTicks, transported.prevBeltPosition, transported.beltPosition);
            BlockPos samplePos = controller.getBlockPos().above(Mth.clamp((int) yPos, 0, height - 1));
            int itemLight = LevelRenderer.getLightColor(level, samplePos);
            boolean isPackage = PackageItem.isPackage(transported.stack);

            ms.pushPose();
            ms.translate(0.5, yPos + (isPackage ? 0.25 : 0.08), 0.5);
            ms.mulPose(Axis.YP.rotationDegrees(facingDeg));

            if (isPackage) {
                ms.scale(0.85f, 0.85f, 0.85f);
            } else {
                ms.mulPose(Axis.XP.rotationDegrees(90.0f));
                ms.scale(0.5f, 0.5f, 0.5f);
            }

            itemRenderer.renderStatic(
                    transported.stack,
                    ItemDisplayContext.FIXED,
                    itemLight,
                    overlay,
                    ms,
                    buffer,
                    level,
                    0
            );
            ms.popPose();
        }
    }

    private static float horizontalFacingAngleDeg(Direction facing) {
        return switch (facing) {
            case NORTH -> 0.0f;
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };
    }
}
