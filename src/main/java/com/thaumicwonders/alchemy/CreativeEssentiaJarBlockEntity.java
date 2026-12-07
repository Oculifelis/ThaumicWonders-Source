package com.thaumicwonders.alchemy;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import com.leclowndu93150.thaumaturge.api.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Creative Essentia Jar: a Thaumaturge jar (labels, phials, braces, tubes, suction, dumping all inherited) whose
 * contents never run out. As in the original, a take of its aspect always succeeds and never deducts.
 */
public class CreativeEssentiaJarBlockEntity extends AbstractBlockEntityJar {
    public CreativeEssentiaJarBlockEntity(BlockPos pos, BlockState state) {
        super(AlchemyContent.CREATIVE_ESSENTIA_JAR_BE.get(), pos, state);
    }

    @Override
    protected boolean doTakeFromContainer(ResourceKey<IAspect> key, int requested) {
        return key != null && key.equals(aspectKey());
    }

    @Override
    public IEssentiaStorage storage(Direction side) {
        IEssentiaStorage jar = super.storage(side);
        return new IEssentiaStorage() {
            @Override
            public AspectList contents() {
                return jar.contents();
            }

            @Override
            public long contentRevision() {
                return jar.contentRevision();
            }

            @Override
            public int insert(Holder<IAspect> aspect, int requested, boolean simulate) {
                return jar.insert(aspect, requested, simulate);
            }

            @Override
            public int extract(Holder<IAspect> aspect, int requested, boolean simulate) {
                return Math.max(0, Math.min(requested, jar.amount(aspect)));
            }

            @Override
            public int insert(Holder<IAspect> aspect, int requested, TransactionContext transaction) {
                return jar.insert(aspect, requested, transaction);
            }

            @Override
            public int extract(Holder<IAspect> aspect, int requested, TransactionContext transaction) {
                return Math.max(0, Math.min(requested, jar.amount(aspect)));
            }
        };
    }
}
