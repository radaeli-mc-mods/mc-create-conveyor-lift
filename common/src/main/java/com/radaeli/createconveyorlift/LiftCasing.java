package com.radaeli.createconveyorlift;

public enum LiftCasing {
    NONE("none"),
    ANDESITE("andesite"),
    BRASS("brass"),
    COPPER("copper"),
    INDUSTRIAL_IRON("industrial_iron");

    private final String serializedName;

    LiftCasing(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public boolean hasCasing() {
        return this != NONE;
    }
}
