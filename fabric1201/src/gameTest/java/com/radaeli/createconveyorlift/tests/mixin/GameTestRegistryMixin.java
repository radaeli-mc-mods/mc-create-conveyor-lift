package com.radaeli.createconveyorlift.tests.mixin;

import java.util.Collection;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.TestFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameTestRegistry.class)
abstract class GameTestRegistryMixin {
    @Inject(method = "getAllTestFunctions", at = @At("RETURN"), cancellable = true)
    private static void createConveyorLift$selectOwnTests(CallbackInfoReturnable<Collection<TestFunction>> cir) {
        if (Boolean.getBoolean("create_conveyor_lift.onlyOwnGameTests")) {
            cir.setReturnValue(cir.getReturnValue().stream()
                    .filter(test -> test.getTestName().startsWith("create_conveyor_lift."))
                    .toList());
        }
    }
}
