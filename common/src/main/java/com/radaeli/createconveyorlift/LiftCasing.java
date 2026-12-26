package com.radaeli.createconveyorlift;

public enum LiftCasing {
    NONE("none"),
    ANDESITE("andesite"),
    BRASS("brass"),
    COPPER("copper"),
    INDUSTRIAL_IRON("industrial_iron"),
    WEATHERED_IRON("weathered_iron"),
    /** Create's Train Casing, by its registry name. */
    RAILWAY("railway");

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
