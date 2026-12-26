package com.radaeli.createconveyorlift.shared1201;

import com.radaeli.createconveyorlift.LiftCasing;
import com.radaeli.createconveyorlift.LiftPart;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class LiftBlockProperties1201 {
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<Casing> CASING = EnumProperty.create("casing", Casing.class);

    private LiftBlockProperties1201() {
    }

    public enum Part implements StringRepresentable {
        BOTTOM(LiftPart.BOTTOM),
        MIDDLE(LiftPart.MIDDLE),
        TOP(LiftPart.TOP);

        private final LiftPart common;

        Part(LiftPart common) {
            this.common = common;
        }

        public LiftPart common() {
            return common;
        }

        public boolean isPort() {
            return common.isPort();
        }

        @Override
        public String getSerializedName() {
            return common.serializedName();
        }
    }

    public enum Casing implements StringRepresentable {
        NONE(LiftCasing.NONE),
        ANDESITE(LiftCasing.ANDESITE),
        BRASS(LiftCasing.BRASS),
        COPPER(LiftCasing.COPPER),
        INDUSTRIAL_IRON(LiftCasing.INDUSTRIAL_IRON);

        private final LiftCasing common;

        Casing(LiftCasing common) {
            this.common = common;
        }

        public LiftCasing common() {
            return common;
        }

        public boolean hasCasing() {
            return common.hasCasing();
        }

        @Override
        public String getSerializedName() {
            return common.serializedName();
        }
    }
}
