package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fortified Jar's block entity: Thaumaturge's plain jar at the block's own capacity. Since Thaumaturge 1.1.0 its
 * jar block entity type only takes its own (final) jar block, so the Fortified Jar has a type of their own.
 */
public class FortifiedJarBlockEntity extends AbstractBlockEntityJar {
    public FortifiedJarBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.FORTIFIED_JAR_BE.get(), pos, state);
    }
}
