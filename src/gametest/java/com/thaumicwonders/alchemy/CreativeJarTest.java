package com.thaumicwonders.alchemy;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import com.thaumicwonders.ThaumicWonders;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = ThaumicWonders.MODID)
public class CreativeJarTest {
    @SubscribeEvent
    public static void registerTestFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(ThaumicWonders.id("creative_jar_storage"), CreativeJarTest::creativeJarStorage));
    }

    private static void creativeJarStorage(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(0, 1, 0));
        level.setBlock(pos, AlchemyContent.CREATIVE_ESSENTIA_JAR.get().defaultBlockState(), 2);
        var storage = level.getCapability(EssentiaCapabilities.STORAGE, pos, Direction.UP);
        helper.assertTrue(storage != null, "top must expose storage");
        helper.assertTrue(level.getCapability(EssentiaCapabilities.STORAGE, pos, null) == null, "unsided query");
        helper.assertTrue(level.getCapability(EssentiaCapabilities.STORAGE, pos, Direction.DOWN) == null, "closed face");
        var aer = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).getOrThrow(TTAspects.AER);
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(storage.insert(aer, 5, tx) == 5, "initial deposit");
        }
        helper.assertTrue(storage.amount(aer) == 0, "aborted deposit must roll back");
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(storage.insert(aer, 5, tx) == 5, "committed deposit");
            tx.commit();
        }
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(storage.extract(aer, 3, tx) == 3, "creative withdrawal");
            tx.commit();
        }
        helper.assertTrue(storage.amount(aer) == 5, "creative withdrawal must preserve contents");
        helper.succeed();
    }
}
