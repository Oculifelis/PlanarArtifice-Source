package com.primalartifice.accretion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** TAR's TileCrystalBlock: which aspect the block is made of. It travels as the item's {@code thaumaturge:crystal_aspect}. */
public class CrystalBlockEntity extends AspectBlockEntity {
    public CrystalBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.CRYSTAL_BLOCK_BE.get(), pos, state);
    }
}
