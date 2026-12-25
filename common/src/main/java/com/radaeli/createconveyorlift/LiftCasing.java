package com.radaeli.createconveyorlift;

public enum LiftCasing {
    NONE("none"),
    ANDESITE("andesite"),
    BRASS("brass");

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
