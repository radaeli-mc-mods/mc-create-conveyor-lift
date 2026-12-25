package com.radaeli.createconveyorlift;

public enum LiftPart {
    BOTTOM("bottom"),
    MIDDLE("middle"),
    TOP("top");

    private final String serializedName;

    LiftPart(String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public boolean isPort() {
        return this == BOTTOM || this == TOP;
    }
}
