package com.radaeli.createconveyorlift.shared1201.client;

import com.radaeli.createconveyorlift.ConveyorLiftCircuit;
import com.radaeli.createconveyorlift.LiftCurtain;
import com.radaeli.createconveyorlift.shared1201.ConveyorLiftBlockEntity1201;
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
import it.unimi.dsi.fastutil.longs.LongArraySet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.createmod.catnip.data.Iterate;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;

/** Every port draws its shaft ends and curtain. The bottom one also draws all trays of the lift. */
public class ConveyorLiftVisual1201 extends KineticBlockEntityVisual<ConveyorLiftBlockEntity1201>
        implements SimpleDynamicVisual {
    private final List<RotatingInstance> shafts = new ArrayList<>();
    private final List<TransformedInstance> flaps = new ArrayList<>();
    private final List<TransformedInstance> trays = new ArrayList<>();
    private final float[] shownFlapAngles = new float[ConveyorLiftCircuit.FLAP_COUNT];
    private int[] segmentLight = new int[0];
    private float shownPhase = Float.NaN;

    public ConveyorLiftVisual1201(VisualizationContext context, ConveyorLiftBlockEntity1201 blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        if (blockEntity.isPort()) {
            var shaftInstancer = instancerProvider()
                    .instancer(AllInstanceTypes.ROTATING, Models.partial(ConveyorLiftPartials1201.SHAFT_STUB));
            for (Direction side : Iterate.directionsInAxis(rotationAxis())) {
                RotatingInstance shaft = shaftInstancer.createInstance();
                shaft.rotateToFace(Direction.SOUTH, side)
                        .setup(blockEntity, rotationAxis())
                        .setPosition(getVisualPosition())
                        .setChanged();
                shafts.add(shaft);
            }
            var flapInstancer = instancerProvider()
                    .instancer(InstanceTypes.TRANSFORMED, Models.partial(ConveyorLiftPartials1201.FLAP));
            for (int i = 0; i < ConveyorLiftCircuit.FLAP_COUNT; i++) {
                flaps.add(flapInstancer.createInstance());
                shownFlapAngles[i] = Float.NaN;
            }
        }
        animate(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        if (!doDistanceLimitThisFrame(ctx)) {
            animate(ctx.partialTick());
        }
    }

    private void animate(float partialTick) {
        if (!flaps.isEmpty()) {
            animateCurtain(partialTick);
        }
        if (blockEntity.isController()) {
            animateTrays(partialTick);
        } else if (!trays.isEmpty()) {
            clearTrays();
        }
    }

    private void animateCurtain(float partialTick) {
        LiftCurtain curtain = blockEntity.getInventory().curtain(blockEntity.isBottomPort());
        for (int i = 0; i < flaps.size(); i++) {
            float angle = ConveyorLiftPoses1201.flapAngle(curtain, i, partialTick);
            if (angle == shownFlapAngles[i]) {
                continue;
            }
            shownFlapAngles[i] = angle;
            TransformedInstance flap = flaps.get(i);
            flap.setIdentityTransform().translate(getVisualPosition());
            ConveyorLiftPoses1201.flap(flap, blockEntity.getPortFacing(), i, angle);
            flap.setChanged();
        }
    }

    private void animateTrays(float partialTick) {
        int height = blockEntity.getLiftHeight();
        if (trays.size() != ConveyorLiftCircuit.trayCount(height)) {
            createTrays(height);
        }
        float phase = blockEntity.getInventory().trayPhase(partialTick);
        if (phase == shownPhase) {
            return;
        }
        shownPhase = phase;
        for (int i = 0; i < trays.size(); i++) {
            ConveyorLiftCircuit.TrayPose pose = ConveyorLiftCircuit.trayPose(phase + i, height);
            TransformedInstance tray = trays.get(i);
            tray.setIdentityTransform().translate(getVisualPosition());
            ConveyorLiftPoses1201.tray(tray, blockEntity.getPortFacing(), pose);
            tray.light(segmentLight[Mth.clamp(Mth.floor(pose.y()), 0, height - 1)]);
            tray.setChanged();
        }
    }

    private void createTrays(int height) {
        clearTrays();
        var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(ConveyorLiftPartials1201.SHELF));
        for (int i = 0; i < ConveyorLiftCircuit.trayCount(height); i++) {
            trays.add(instancer.createInstance());
        }
        segmentLight = new int[height];
        readSegmentLight();
        trackLightSections();
    }

    private void clearTrays() {
        trays.forEach(TransformedInstance::delete);
        trays.clear();
        shownPhase = Float.NaN;
    }

    @Override
    public void setSectionCollector(SectionCollector collector) {
        super.setSectionCollector(collector);
        trackLightSections();
    }

    /** A tall lift crosses several chunk sections, and its trays need the light of all of them. */
    private void trackLightSections() {
        if (lightSections == null || segmentLight.length == 0) {
            return;
        }
        LongSet sections = new LongArraySet();
        for (int i = 0; i < segmentLight.length; i++) {
            sections.add(SectionPos.asLong(pos.above(i)));
        }
        lightSections.sections(sections);
    }

    private void readSegmentLight() {
        for (int i = 0; i < segmentLight.length; i++) {
            segmentLight[i] = LevelRenderer.getLightColor(level, pos.above(i));
        }
        shownPhase = Float.NaN;
    }

    @Override
    public void update(float partialTick) {
        for (RotatingInstance shaft : shafts) {
            shaft.setup(blockEntity, rotationAxis()).setChanged();
        }
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shafts.toArray(RotatingInstance[]::new));
        relight(flaps.toArray(TransformedInstance[]::new));
        readSegmentLight();
    }

    @Override
    protected void _delete() {
        shafts.forEach(RotatingInstance::delete);
        flaps.forEach(TransformedInstance::delete);
        clearTrays();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        shafts.forEach(consumer);
        flaps.forEach(consumer);
        trays.forEach(consumer);
    }
}
