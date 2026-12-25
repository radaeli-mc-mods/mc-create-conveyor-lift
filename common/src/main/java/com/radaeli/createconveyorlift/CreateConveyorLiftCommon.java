package com.radaeli.createconveyorlift;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CreateConveyorLiftCommon {
    public static final String MOD_ID = "create_conveyor_lift";
    public static final String MOD_NAME = "Create: Conveyor Lift";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private CreateConveyorLiftCommon() {
    }

    public static void init(String loaderName) {
        LOGGER.info("{} initialized on {}", MOD_NAME, loaderName);
    }
}
