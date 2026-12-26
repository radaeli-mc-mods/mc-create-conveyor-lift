package com.radaeli.createconveyorlift.shared1201.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlock1201;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.ghostblock.GhostBlockParams;
import net.createmod.catnip.ghostblock.GhostBlockRenderer;
import net.createmod.catnip.ghostblock.GhostBlocks;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The ends of a lift that is still being placed, in the size and with the moving parts they will have.
 * The segments in between are left out.
 */
final class ConveyorLiftGhost1201 extends GhostBlockRenderer {
    private static final Object SLOT = "conveyor_lift_preview";
    private static final int ALPHA = 175;

    private final ConveyorLiftBlock1201 block;
    private final BlockPos bottomPos;
    private final int height;
    private final Direction bottomFacing;
    private final Direction topFacing;
    private final boolean showTop;
    private final boolean valid;

    private ConveyorLiftGhost1201(ConveyorLiftBlock1201 block, BlockPos bottomPos, int height, Direction bottomFacing,
                              Direction topFacing, boolean showTop, boolean valid) {
        this.block = block;
        this.bottomPos = bottomPos;
        this.height = height;
        this.bottomFacing = bottomFacing;
        this.topFacing = topFacing;
        this.showTop = showTop;
        this.valid = valid;
    }

    /** Both ends of a lift. */
    static void show(ConveyorLiftBlock1201 block, BlockPos bottomPos, int height, Direction bottomFacing,
                     Direction topFacing, boolean valid) {
        show(new ConveyorLiftGhost1201(block, bottomPos, height, bottomFacing, topFacing, true, valid));
    }

    /** The first end, while the second one is not in sight. */
    static void showStart(ConveyorLiftBlock1201 block, BlockPos pos, Direction facing, boolean valid) {
        show(new ConveyorLiftGhost1201(block, pos, 3, facing, facing, false, valid));
    }

    private static void show(ConveyorLiftGhost1201 ghost) {
        GhostBlocks.getInstance().showGhost(SLOT, ghost, GhostBlockParams.of(ghost.block), 1);
    }

    @Override
    public void render(PoseStack ms, SuperRenderTypeBuffer buffer, Vec3 camera, GhostBlockParams params) {
        VertexConsumer consumer = buffer.getEarlyBuffer(RenderType.translucent());
        ms.pushPose();
        ms.translate(bottomPos.getX() - camera.x, bottomPos.getY() - camera.y, bottomPos.getZ() - camera.z);
        renderPort(ms, consumer, 0, bottomFacing);
        if (showTop) {
            renderPort(ms, consumer, height - 1, topFacing);
        }
        renderTrays(ms, consumer);
        ms.popPose();
    }

    private BlockState segment(int index) {
        return block.segmentState(index, height, bottomFacing, topFacing);
    }

    private void renderSegment(PoseStack ms, VertexConsumer consumer, int index) {
        ms.pushPose();
        ms.translate(0.0f, index, 0.0f);
        draw(CachedBuffers.block(segment(index)), ms, consumer);
        ms.popPose();
    }

    private void renderPort(PoseStack ms, VertexConsumer consumer, int index, Direction facing) {
        renderSegment(ms, consumer, index);
        BlockState state = segment(index);
        ms.pushPose();
        ms.translate(0.0f, index, 0.0f);
        for (Direction side : Iterate.directionsInAxis(block.getRotationAxis(state))) {
            draw(CachedBuffers.partialFacing(ConveyorLiftPartials1201.SHAFT_STUB, state, side), ms, consumer);
        }
        for (int i = 0; i < ConveyorLiftCircuit.FLAP_COUNT; i++) {
            ms.pushPose();
            ConveyorLiftPoses1201.flap(TransformStack.of(ms), facing, i, 0.0f);
            draw(CachedBuffers.partial(ConveyorLiftPartials1201.FLAP, state), ms, consumer);
            ms.popPose();
        }
        ms.popPose();
    }

    /** Trays where a new lift has them, as far as they are inside of the ends. */
    private void renderTrays(PoseStack ms, VertexConsumer consumer) {
        for (int i = 0; i < ConveyorLiftCircuit.trayCount(height); i++) {
            ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(i, height);
            int index = Mth.floor(pose.y());
            if (index > 0 && (index < height - 1 || !showTop)) {
                continue;
            }
            ms.pushPose();
            ConveyorLiftPoses1201.tray(TransformStack.of(ms), bottomFacing, pose);
            draw(CachedBuffers.partial(ConveyorLiftPartials1201.SHELF, segment(0)), ms, consumer);
            ms.popPose();
        }
    }

    private void draw(SuperByteBuffer model, PoseStack ms, VertexConsumer consumer) {
        int others = valid ? 255 : 100;
        model.light(LightTexture.FULL_BRIGHT)
                .color(255, others, others, ALPHA)
                .renderInto(ms, consumer);
    }
}
