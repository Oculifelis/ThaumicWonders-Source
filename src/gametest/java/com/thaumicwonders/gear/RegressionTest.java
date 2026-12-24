package com.thaumicwonders.gear;

import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.thaumicwonders.ThaumicWonders;
import com.thaumicwonders.alchemy.AlchemyContent;
import com.thaumicwonders.data.EquipmentRules;
import com.thaumicwonders.eldritch.EldritchContent;
import com.thaumicwonders.eldritch.PortalGeneratorBlockEntity;
import com.thaumicwonders.eldritch.VoidPortal;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import top.theillusivec4.curios.api.SlotContext;

/** Regression checks for faults found in play: each one fails on the code before its fix. */
@EventBusSubscriber(modid = ThaumicWonders.MODID)
public class RegressionTest {
    @SubscribeEvent
    public static void registerTestFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            registry.register(ThaumicWonders.id("generator_keeps_its_neighbours_portal"), RegressionTest::generatorKeepsItsNeighboursPortal);
            registry.register(ThaumicWonders.id("refused_fire_arrow_leaves_no_fire"), RegressionTest::refusedFireArrowLeavesNoFire);
            registry.register(ThaumicWonders.id("dispenser_pours_quicksilver"), RegressionTest::dispenserPoursQuicksilver);
            registry.register(ThaumicWonders.id("panacea_follows_its_data"), RegressionTest::panaceaFollowsItsData);
            registry.register(ThaumicWonders.id("goggles_renew_once_a_second"), RegressionTest::gogglesRenewOnceASecond);
            registry.register(ThaumicWonders.id("set_bonus_is_sent_only_when_it_changes"), RegressionTest::setBonusIsSentOnlyWhenItChanges);
            registry.register(ThaumicWonders.id("machines_drop_without_a_tool"), RegressionTest::machinesDropWithoutATool);
            registry.register(ThaumicWonders.id("carpet_keeps_its_name"), RegressionTest::carpetKeepsItsName);
            registry.register(ThaumicWonders.id("bad_gear_data_falls_back"), RegressionTest::badGearDataFallsBack);
        });
    }

    private static void generatorKeepsItsNeighboursPortal(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos first = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockPos second = first.east();
        BlockState generator = EldritchContent.PORTAL_GENERATOR.get().defaultBlockState();
        helper.assertTrue(!generator.canOcclude(), "a portal generator must not hide the faces of the blocks around it");
        level.setBlock(first, generator, Block.UPDATE_ALL);
        level.setBlock(second, generator, Block.UPDATE_ALL);
        var one = (PortalGeneratorBlockEntity) level.getBlockEntity(first);
        var two = (PortalGeneratorBlockEntity) level.getBlockEntity(second);
        one.spawnPortal();
        two.spawnPortal();
        VoidPortal kept = two.activePortal();
        VoidPortal closed = one.activePortal();
        helper.assertTrue(kept != null && closed != null && kept != closed, "each generator must find its own portal");
        level.removeBlock(first, false);
        helper.assertTrue(closed.isRemoved(), "breaking a generator must close its portal");
        helper.assertTrue(!kept.isRemoved() && two.activePortal() == kept, "the generator next door must keep its portal");
        level.removeBlock(second, false);
        helper.assertTrue(kept.isRemoved(), "no portal may be left without a generator");
        helper.succeed();
    }

    /** Opens the arrow's hit handling to the test. */
    private static final class Probe extends PrimalArrowEntity {
        Probe(ServerLevel level, Entity target) {
            super(level, target.getX(), target.getY(), target.getZ(), new ItemStack(GearContent.arrowItem(Kind.FIRE)), Kind.FIRE);
            setDeltaMovement(0.0, 0.0, 1.0);
        }

        void strike(Entity target) {
            onHitEntity(new EntityHitResult(target));
        }
    }

    private static void refusedFireArrowLeavesNoFire(GameTestHelper helper) {
        var level = helper.getLevel();
        Pig pig = pig(helper);
        pig.setInvulnerable(true);
        new Probe(level, pig).strike(pig);
        helper.assertTrue(pig.getRemainingFireTicks() <= 0, "a refused fire arrow left its target burning");
        pig.setInvulnerable(false);
        new Probe(level, pig).strike(pig);
        helper.assertTrue(pig.getRemainingFireTicks() > 0, "a fire arrow that hits must light its target");
        helper.succeed();
    }

    private static Pig pig(GameTestHelper helper) {
        Pig pig = new Pig(EntityType.PIG, helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
        pig.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        return pig;
    }

    private static void dispenserPoursQuicksilver(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        BlockState dispenser = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP);
        level.setBlock(pos, dispenser, Block.UPDATE_ALL);
        var source = new BlockSource(level, pos, dispenser, (DispenserBlockEntity) level.getBlockEntity(pos));
        var bucket = AlchemyContent.QUICKSILVER_BUCKET.get();
        var behavior = DispenserBlock.DISPENSER_REGISTRY.get(bucket);
        helper.assertTrue(behavior != null, "no dispenser behavior for the quicksilver bucket");
        ItemStack left = behavior.dispense(source, new ItemStack(bucket));
        helper.assertTrue(left.is(Items.BUCKET), "the dispenser must keep the empty bucket");
        helper.assertTrue(level.getBlockState(pos.above()).is(AlchemyContent.QUICKSILVER_BLOCK.get()), "no quicksilver was poured");
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.succeed();
    }

    private static void panaceaFollowsItsData(GameTestHelper helper) {
        var level = helper.getLevel();
        Pig pig = pig(helper);
        pig.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
        AlchemyContent.PANACEA.get().finishUsingItem(new ItemStack(AlchemyContent.PANACEA.get()), level, pig);
        helper.assertTrue(!pig.hasEffect(MobEffects.WEAKNESS), "panacea must clear harmful effects");
        helper.assertTrue(has(pig, MobEffects.REGENERATION, 100, 1) && has(pig, MobEffects.ABSORPTION, 2400, 0)
                && pig.getActiveEffects().size() == 2, "panacea effects: " + pig.getActiveEffects());
        pig.removeAllEffects();
        AlchemyContent.ENCHANTED_PANACEA.get().finishUsingItem(new ItemStack(AlchemyContent.ENCHANTED_PANACEA.get()), level, pig);
        helper.assertTrue(has(pig, MobEffects.REGENERATION, 400, 1) && has(pig, MobEffects.RESISTANCE, 6000, 0)
                && has(pig, MobEffects.FIRE_RESISTANCE, 6000, 0) && has(pig, MobEffects.ABSORPTION, 2400, 3)
                && has(pig, TTMobEffects.WARP_WARD, 18000, 0) && pig.getActiveEffects().size() == 5,
                "enchanted panacea effects: " + pig.getActiveEffects());
        helper.succeed();
    }

    private static boolean has(LivingEntity entity, Holder<MobEffect> effect, int ticks, int amplifier) {
        MobEffectInstance active = entity.getEffect(effect);
        return active != null && active.getDuration() == ticks && active.getAmplifier() == amplifier;
    }

    private static void gogglesRenewOnceASecond(GameTestHelper helper) {
        Pig wearer = pig(helper);
        ItemStack goggles = new ItemStack(GearContent.NIGHT_VISION_GOGGLES.get());
        goggles.set(TTDataComponents.CHARGE.get(), 10);
        int[] renewals = {0};
        Consumer<MobEffectEvent.Added> count = event -> {
            if (event.getEntity() == wearer) {
                renewals[0]++;
            }
        };
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Added.class, count);
        try {
            for (int tick = 1; tick <= 40; tick++) {
                wearer.tickCount = tick;
                GearContent.NIGHT_VISION_GOGGLES.get().curioTick(new SlotContext("head", wearer, 0, false, true), goggles);
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(count);
        }
        helper.assertTrue(wearer.hasEffect(MobEffects.NIGHT_VISION), "charged goggles must give Night Vision");
        helper.assertTrue(renewals[0] == 3, "Night Vision was sent " + renewals[0] + " times in two seconds");
        helper.succeed();
    }

    private static void setBonusIsSentOnlyWhenItChanges(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GearContent.VOID_FORTRESS_HELM.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GearContent.VOID_FORTRESS_CHEST.get()));
        player.tickCount = 10;
        double before = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        GearEvents.playerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == before + 1.0, "two pieces must add one toughness");
        player.getAttributes().getAttributesToSync().clear();
        GearEvents.playerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.getAttributes().getAttributesToSync().isEmpty(), "an unchanged set bonus was sent again");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        GearEvents.playerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == before, "the bonus must go with the set");
        helper.succeed();
    }

    private static void machinesDropWithoutATool(GameTestHelper helper) {
        for (Block block : List.of(AlchemyContent.EVERBURNING_URN.get(), AlchemyContent.FLUX_DISTILLER.get(), AlchemyContent.ALKAHEST_VAT.get(),
                EldritchContent.PORTAL_ANCHOR.get(), EldritchContent.PORTAL_GENERATOR.get())) {
            helper.assertTrue(!block.defaultBlockState().requiresCorrectToolForDrops(), block + " is lost when broken by hand");
        }
        helper.succeed();
    }

    private static void carpetKeepsItsName(GameTestHelper helper) {
        var carpet = new FlyingCarpetEntity(GearContent.FLYING_CARPET_ENTITY.get(), helper.getLevel());
        Component name = Component.literal("Magic");
        carpet.setCustomName(name);
        carpet.setVisCharge(7);
        ItemStack rolled = carpet.toItem();
        helper.assertTrue(name.equals(rolled.get(DataComponents.CUSTOM_NAME)), "a rolled up carpet lost its name");
        helper.assertTrue(rolled.getOrDefault(TTDataComponents.CHARGE.get(), 0) == 7, "a rolled up carpet lost its vis");
        helper.succeed();
    }

    private static void badGearDataFallsBack(GameTestHelper helper) {
        helper.assertTrue(EquipmentRules.equipSound(ThaumicWonders.id("missing")) == SoundEvents.ARMOR_EQUIP_GENERIC, "unknown sound");
        var builder = DataComponentMap.builder();
        EquipmentRules.repairable(builder, helper.getLevel().registryAccess(), TagKey.create(Registries.ITEM, ThaumicWonders.id("missing")));
        helper.assertTrue(builder.build().isEmpty(), "an unknown repair tag must leave the item as it was");
        helper.succeed();
    }
}
