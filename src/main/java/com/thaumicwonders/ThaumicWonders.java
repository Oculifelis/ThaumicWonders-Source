package com.thaumicwonders;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import com.thaumicwonders.alchemy.AlchemyContent;
import com.thaumicwonders.devices.DevicesContent;
import com.thaumicwonders.eldritch.EldritchContent;
import com.thaumicwonders.gear.GearContent;
import com.thaumicwonders.primordial.PrimordialContent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

/**
 * Thaumic Wonders (daedalus4096, Thaumcraft 6), ported to Thaumaturge on NeoForge 26.1.2. Content is split into five
 * groups, each a package with its own {@code *Content} class holding its registrations and listeners (see
 * docs/COVERAGE.md for which feature lives where).
 */
@Mod(ThaumicWonders.MODID)
public final class ThaumicWonders {
    public static final String MODID = "thaumaturgicwonders";
    public static final Logger LOG = LogUtils.getLogger();
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MODID);

    public ThaumicWonders(IEventBus modBus, ModContainer container, Dist dist) {
        // The startup config is read here, before anything registers, so the group switches hold for the whole run.
        container.registerConfig(ModConfig.Type.STARTUP, TWConfig.SPEC, TWConfig.FILE);
        CONDITIONS.register("feature", () -> FeatureCondition.CODEC);
        CONDITIONS.register(modBus);
        // The groups add to the shared registers from their static fields, so they load before the registers attach.
        // A switched-off group's class is never loaded, so it registers nothing.
        if (TWConfig.Group.ALCHEMY.on()) {
            AlchemyContent.init(modBus);
        }
        if (TWConfig.Group.DEVICES.on()) {
            DevicesContent.init(modBus);
        }
        if (TWConfig.Group.PRIMORDIAL.on()) {
            PrimordialContent.init(modBus);
        }
        if (TWConfig.Group.GEAR.on()) {
            GearContent.init(modBus);
        }
        if (TWConfig.Group.ELDRITCH.on()) {
            EldritchContent.init(modBus);
        }
        if (TWConfig.Group.ALCHEMY.on() || TWConfig.Group.ELDRITCH.on()) {
            NeoForge.EVENT_BUS.addListener(com.thaumicwonders.alchemy.FluxExplosion::onDetonate);
        }
        modBus.addListener(com.thaumicwonders.data.DeviceRules::register);
        com.thaumicwonders.data.ResearchLinks.init();
        TWRegistry.register(modBus);
        if (dist == Dist.CLIENT) {
            com.thaumicwonders.client.TWClient.init(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
