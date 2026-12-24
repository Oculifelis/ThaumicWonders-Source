package com.thaumicwonders.gear;

import com.mojang.serialization.Codec;
import com.thaumicwonders.data.ArrowProfile;
import java.util.Locale;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.thaumicwonders.util.ValueInput;
import com.thaumicwonders.util.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * One entity for all six Primal Arrows, told apart by a synced, saved type. Air and order arrows ignore armour and
 * fire arrows do fire damage (both in {@link GearEvents}); earth arrows hit 1.5x as hard, order and entropy 0.8x.
 * Water arrows fly through water undamped and never burn; fire arrows always set their target alight. On a hit,
 * water slows (Slowness V, 10 s), order weakens (Weakness V, 10 s) and entropy withers (Wither I, 5 s). Like the
 * original, they cannot be picked back up outside creative.
 */
public class PrimalArrowEntity extends AbstractArrow {
    private static final EntityDataAccessor<Integer> ARROW_TYPE = SynchedEntityData.defineId(PrimalArrowEntity.class, EntityDataSerializers.INT);
    private static final double BASE_DAMAGE = 2.0;

    /** Set while a hit is worked out: whether the target took it. */
    private boolean landed;

    public enum Kind implements StringRepresentable {
        AIR, EARTH, FIRE, WATER, ORDER, ENTROPY;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        @Override
        public String getSerializedName() {
            return this.id();
        }

        public double damage() {
            return ArrowProfile.of(GearContent.arrowItem(this)).damage();
        }

        public static Kind byOrdinal(int i) {
            Kind[] all = values();
            return i >= 0 && i < all.length ? all[i] : AIR;
        }
    }

    public PrimalArrowEntity(EntityType<? extends PrimalArrowEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.CREATIVE_ONLY;
    }

    public PrimalArrowEntity(Level level, LivingEntity owner, ItemStack ammo, @Nullable ItemStack weapon, Kind kind) {
        super(GearContent.PRIMAL_ARROW_ENTITY.get(), owner, level, ammo, weapon);
        this.setKind(kind);
        this.setBaseDamage(BASE_DAMAGE * kind.damage());
        this.pickup = Pickup.CREATIVE_ONLY;
    }

    public PrimalArrowEntity(Level level, double x, double y, double z, ItemStack ammo, Kind kind) {
        super(GearContent.PRIMAL_ARROW_ENTITY.get(), x, y, z, level, ammo, null);
        this.setKind(kind);
        this.setBaseDamage(BASE_DAMAGE * kind.damage());
        this.pickup = Pickup.CREATIVE_ONLY;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ARROW_TYPE, 0);
    }

    public Kind kind() {
        return Kind.byOrdinal(this.entityData.get(ARROW_TYPE));
    }

    public ArrowProfile profile() {
        return ArrowProfile.of(GearContent.arrowItem(kind()));
    }

    public void setKind(Kind kind) {
        this.entityData.set(ARROW_TYPE, kind.ordinal());
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag outputTag) {
        ValueOutput output = new ValueOutput(outputTag, registryAccess());
        super.addAdditionalSaveData(output.tag());
        output.store("arrow_type", Kind.CODEC, this.kind());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag inputTag) {
        ValueInput input = new ValueInput(inputTag, registryAccess());
        super.readAdditionalSaveData(input.tag());
        this.setKind(input.read("arrow_type", Kind.CODEC).orElse(Kind.AIR));
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(GearContent.arrowItem(this.kind()));
    }

    @Override
    public void tick() {
        // Water arrows cannot burn.
        if (profile().extinguish() && this.isOnFire()) {
            this.clearFire();
        }
        super.tick();
    }

    @Override
    protected float getWaterInertia() {
        // Water arrows fly normally underwater.
        return profile().waterInertia().orElseGet(super::getWaterInertia);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        ArrowProfile rule = profile();
        float seconds = isOnFire() ? rule.burningSeconds() : rule.igniteSeconds();
        Entity target = hit.getEntity();
        boolean lights = seconds > 0 && !(target instanceof EnderMan);
        int fireBefore = target.getRemainingFireTicks();
        if (lights) {
            // Fire arrows always light the target, longer if the arrow itself burns.
            target.igniteForSeconds(seconds);
        }
        landed = false;
        super.onHitEntity(hit);
        if (lights && !landed && target instanceof LivingEntity) {
            // A refused hit (PvP off, a protected area, a shield) must not leave the target burning, as with vanilla arrows.
            target.setRemainingFireTicks(fireBefore);
        }
    }

    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        landed = true;
        profile().applyEffects(target, getEffectSource());
    }
}
