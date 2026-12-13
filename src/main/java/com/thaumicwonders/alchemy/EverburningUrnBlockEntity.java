package com.thaumicwonders.alchemy;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Eternal Brazier (registry id everburning_urn): a base defence. Once a second, if a hostile mob is within 11 blocks,
 * it drains 0.05 vis from the aura, sets up to 8 of them alight and burns them for 2 damage. With no vis in the
 * aura it does nothing. Fire-immune mobs are ignored.
 */
public class EverburningUrnBlockEntity extends AlchemyBlockEntity {
    public static final double RANGE = 11.0;
    public static final float VIS_PER_PULSE = 0.05F;
    public static final float PULSE_DAMAGE = 2.0F;
    public static final int MAX_TARGETS = 8;

    private int counter;

    public EverburningUrnBlockEntity(BlockPos pos, BlockState state) {
        super(AlchemyContent.EVERBURNING_URN_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EverburningUrnBlockEntity brazier) {
        brazier.counter++;
        if (brazier.counter % 20 != 0) {
            return;
        }
        Vec3 centre = Vec3.atCenterOf(pos);
        AABB box = new AABB(pos).inflate(RANGE);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof Enemy && e.isAlive() && !e.fireImmune() && e.position().distanceToSqr(centre) <= RANGE * RANGE);
        if (targets.isEmpty()) {
            return;
        }
        if (AuraHelper.drainVis(level, pos, VIS_PER_PULSE, true) < VIS_PER_PULSE * 0.99F) {
            return;
        }
        float drained = AuraHelper.drainVis(level, pos, VIS_PER_PULSE, false);
        if (drained < VIS_PER_PULSE * 0.99F) {
            return;
        }
        ServerLevel sl = (ServerLevel) level;
        int hit = 0;
        for (LivingEntity mob : targets) {
            if (hit++ >= MAX_TARGETS) {
                break;
            }
            mob.igniteForSeconds(6.0F);
            mob.hurtServer(sl, level.damageSources().inFire(), PULSE_DAMAGE);
        }
    }
}
