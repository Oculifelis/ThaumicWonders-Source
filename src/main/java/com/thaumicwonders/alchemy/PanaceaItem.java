package com.thaumicwonders.alchemy;

import com.thaumicwonders.data.PanaceaProfile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Panacea (6 hunger, saturation 1.8, always edible). Eating it first clears every harmful effect, then gives the
 * effects of its entry in the {@code thaumaturgicwonders:panacea} data map ({@link PanaceaProfile}): Regeneration II 100
 * ticks and Absorption I 2400 ticks. The enchanted one gives Regeneration II 400, Resistance I 6000, Fire Resistance
 * 6000, Absorption IV 2400 and Warp Ward 18000 instead.
 */
public class PanaceaItem extends Item {
    public PanaceaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            PanaceaProfile.of(this).apply(entity);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
