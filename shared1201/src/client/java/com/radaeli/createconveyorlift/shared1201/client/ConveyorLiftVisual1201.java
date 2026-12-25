package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.ConveyorLiftConfigValues;
import com.radaeli.createconveyorlift.ConveyorLiftMath;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

public class ConveyorLiftVisual1201 extends KineticBlockEntityVisual<ConveyorLiftBlockEntity1201>
        implements SimpleDynamicVisual {
    private RotatingInstance shaft;
    private final List<TransformedInstance> shelves = new ArrayList<>();
    private int lastShelfCount = 0;

    public ConveyorLiftVisual1201(VisualizationContext context, ConveyorLiftBlockEntity1201 blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        if (blockEntity.isPort()) {
            shaft = instancerProvider()
                    .instancer(AllInstanceTypes.ROTATING, Models.partial(AllPartialModels.SHAFT))
                    .createInstance();
            shaft.rotateToFace(Direction.UP, rotationAxis())
                    .setup(blockEntity, rotationAxis())
                    .setPosition(getVisualPosition())
                    .setChanged();
        }
        rebuildShelvesIfNeeded();
        animateShelves();
    }

    private void rebuildShelvesIfNeeded() {
        if (!blockEntity.isController()) {
            clearShelves();
            return;
        }
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, blockEntity.getLiftHeight());
        int desired = Math.max(2, Math.round(height / ConveyorLiftConfigValues.SHELF_SPACING));
        if (desired == lastShelfCount && shelves.size() == desired) {
            return;
        }
        clearShelves();
        var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(ConveyorLiftPartials1201.SHELF));
        for (int i = 0; i < desired; i++) {
            shelves.add(instancer.createInstance());
        }
        lastShelfCount = desired;
        updateLight(0.0f);
    }

    private void clearShelves() {
        for (TransformedInstance shelf : shelves) {
            shelf.delete();
        }
        shelves.clear();
        lastShelfCount = 0;
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        rebuildShelvesIfNeeded();
        if (!shelves.isEmpty()) {
            animateShelves();
        }
    }

    private void animateShelves() {
        if (!blockEntity.isController() || shelves.isEmpty()) {
            return;
        }
        int height = Math.max(ConveyorLiftConfigValues.MIN_HEIGHT, blockEntity.getLiftHeight());
        float speed = blockEntity.getLiftMovementSpeed();
        float renderTime = AnimationTickHolder.getRenderTime(level);
        float scrollDistance = speed * renderTime;
        float yAngleRad = horizontalFacingAngleRad(blockEntity.getPortFacing());
        BlockPos visualPos = getVisualPosition();

        for (int i = 0; i < shelves.size(); i++) {
            float yPos = ConveyorLiftMath.wrappedShelfPosition(i, ConveyorLiftConfigValues.SHELF_SPACING, scrollDistance, height);
            float foldDeg = ConveyorLiftMath.shelfFoldAngleDegrees(yPos, height);
            TransformedInstance shelf = shelves.get(i);
            shelf.setIdentityTransform()
                    .translate(visualPos.getX(), visualPos.getY() + yPos - 0.5f, visualPos.getZ())
                    .center()
                    .rotateY(yAngleRad)
                    .uncenter()
                    .translate(0.5f, 0.5f, 0.75f)
                    .rotateX(foldDeg * Mth.DEG_TO_RAD)
                    .translate(-0.5f, -0.5f, -0.75f)
                    .setChanged();
        }
    }

    @Override
    public void update(float pt) {
        if (shaft != null) {
            shaft.setup(blockEntity, rotationAxis()).setChanged();
        }
        rebuildShelvesIfNeeded();
    }

    @Override
    public void updateLight(float partialTick) {
        if (shaft != null) {
            relight(shaft);
        }
        if (!shelves.isEmpty()) {
            relight(pos, shelves.toArray(new TransformedInstance[0]));
        }
    }

    @Override
    protected void _delete() {
        if (shaft != null) {
            shaft.delete();
            shaft = null;
        }
        clearShelves();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (shaft != null) {
            consumer.accept(shaft);
        }
        for (TransformedInstance shelf : shelves) {
            consumer.accept(shelf);
        }
    }

    private static float horizontalFacingAngleRad(Direction facing) {
        return switch (facing) {
            case NORTH -> 0.0f;
            case EAST -> -Mth.HALF_PI;
            case SOUTH -> Mth.PI;
            case WEST -> Mth.HALF_PI;
            default -> 0.0f;
        };
    }
}
