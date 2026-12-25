package com.radaeli.createconveyorlift.forge1201;

import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod(CreateConveyorLiftCommon.MOD_ID)
public final class CreateConveyorLiftForge {
    public CreateConveyorLiftForge() {
        CreateConveyorLiftCommon.init("Forge 1.20.1");
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> CreateConveyorLiftForgeClient::init);
    }
}
