package com.thaumicwonders.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumicwonders.ThaumicWonders;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/** What eating a Panacea does: whether it clears every harmful effect first, then the effects it gives. */
public record PanaceaProfile(boolean curesHarmful, List<MobEffectInstance> effects) {
    private static final Codec<PanaceaProfile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("cures_harmful", true).forGetter(PanaceaProfile::curesHarmful),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(PanaceaProfile::effects)
    ).apply(i, PanaceaProfile::new));
    public static final DataMapType<Item, PanaceaProfile> TYPE = DataMapType.builder(
            ThaumicWonders.id("panacea"), Registries.ITEM, CODEC).build();
    /** Without an entry it still cures. */
    private static final PanaceaProfile CURE_ONLY = new PanaceaProfile(true, List.of());

    public static PanaceaProfile of(Item item) {
        PanaceaProfile rule = item.builtInRegistryHolder().getData(TYPE);
        return rule == null ? CURE_ONLY : rule;
    }

    public void apply(LivingEntity eater) {
        if (curesHarmful) {
            List<Holder<MobEffect>> harmful = new ArrayList<>();
            for (MobEffectInstance effect : eater.getActiveEffects()) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    harmful.add(effect.getEffect());
                }
            }
            harmful.forEach(eater::removeEffect);
        }
        for (MobEffectInstance effect : effects) {
            eater.addEffect(new MobEffectInstance(effect));
        }
    }
}
