package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftItem1201;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ConveyorLiftPlacementHandler1201 {
    private static final Object OUTLINE_COLUMN = "conveyor_lift_preview_column";
    private static final Object OUTLINE_START_PORT = "conveyor_lift_preview_start_port";
    private static final Object OUTLINE_END_PORT = "conveyor_lift_preview_end_port";

    private ConveyorLiftPlacementHandler1201() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Level level = mc.level;
        if (player == null || level == null) {
            return;
        }

        ItemStack held = findHeldLiftStack(player);
        if (held.isEmpty() || !ConveyorLiftItem1201.hasPendingStart(held)) {
            return;
        }

        BlockPos startPos = ConveyorLiftItem1201.getPendingStartPos(held);
        Direction startFacing = ConveyorLiftItem1201.getPendingStartFacing(held);

        BlockPos targetPos = startPos.above();
        Direction endFacing = player.getDirection().getOpposite();
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos clicked = bhr.getBlockPos();
            targetPos = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(bhr.getDirection());
            endFacing = ConveyorLiftItem1201.resolvePortFacing(level, clicked, bhr.getDirection(), player);
        }

        ConveyorLiftMath.ColumnSpan span = ConveyorLiftMath.validateSpan(
                startPos.getX(), startPos.getY(), startPos.getZ(),
                targetPos.getX(), targetPos.getY(), targetPos.getZ(),
                ConveyorLiftConfigValues.maxHeight()
        );

        boolean valid = span.valid() && ConveyorLiftItem1201.isColumnClear(level, new BlockPos(span.x(), span.bottomY(), span.z()), span.height());
        int color = valid ? 0x62C96B : 0xEA5C2B;

        if (span.valid()) {
            AABB columnBox = new AABB(
                    span.x(), span.bottomY(), span.z(),
                    span.x() + 1.0, span.topY() + 1.0, span.z() + 1.0
            );
            Outliner.getInstance()
                    .showAABB(OUTLINE_COLUMN, columnBox)
                    .colored(color)
                    .lineWidth(1.0f / 16.0f);

            showPortArrow(OUTLINE_START_PORT, startPos, startFacing, 0x39A0ED);
            showPortArrow(OUTLINE_END_PORT, targetPos, endFacing, color);
        } else {
            Outliner.getInstance()
                    .showAABB(OUTLINE_COLUMN, new AABB(startPos))
                    .colored(0xEA5C2B)
                    .lineWidth(1.0f / 16.0f);
            showPortArrow(OUTLINE_START_PORT, startPos, startFacing, 0x39A0ED);
        }
    }

    private static void showPortArrow(Object key, BlockPos pos, Direction facing, int color) {
        Vec3 center = Vec3.atCenterOf(pos);
        Vec3 tip = center.add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.85));
        Outliner.getInstance()
                .showLine(key, center, tip)
                .colored(color)
                .lineWidth(2.0f / 16.0f);
    }

    private static ItemStack findHeldLiftStack(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof ConveyorLiftItem1201) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof ConveyorLiftItem1201) {
            return off;
        }
        return ItemStack.EMPTY;
    }
}
