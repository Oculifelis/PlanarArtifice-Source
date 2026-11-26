package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The Fortified Jar's block entity: Thaumaturge's plain jar at the block's own capacity, under a type of its own. */
public class FortifiedJarBlockEntity extends AbstractBlockEntityJar {
    public FortifiedJarBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.FORTIFIED_JAR_BE.get(), pos, state);
    }

    @Override
    public int capacity() {
        return getBlockState().getBlock() instanceof FortifiedJarBlock jar ? jar.jarCapacity() : PAAccretion.FORTIFIED_JAR_CAPACITY;
    }
}
