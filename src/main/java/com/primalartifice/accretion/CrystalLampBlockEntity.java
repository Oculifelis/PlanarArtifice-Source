package com.primalartifice.accretion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The Crystal Lamp's crystal (TAR's TileCrystalLamp); it drops when the lamp is broken. */
public class CrystalLampBlockEntity extends AspectBlockEntity {
    public CrystalLampBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.CRYSTAL_LAMP_BE.get(), pos, state);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && aspect() != null) {
            Block.popResource(level, pos, CrystalLampBlock.crystal(aspect()));
        }
    }
}
