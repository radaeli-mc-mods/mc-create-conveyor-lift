package com.radaeli.createconveyorlift.tests;

import com.mojang.authlib.GameProfile;
import com.radaeli.createconveyorlift.CreateConveyorLiftCommon;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;

@GameTestHolder(CreateConveyorLiftCommon.MOD_ID)
public final class TestPlatform1201 {
    private TestPlatform1201() {
    }

    @GameTestGenerator
    public static List<TestFunction> generate() {
        return ConveyorLiftScenarios1201.generate();
    }

    static ServerPlayer fakePlayer(GameTestHelper helper, boolean creative) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "lift-test"));
        player.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        player.getInventory().clearContent();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }
}
