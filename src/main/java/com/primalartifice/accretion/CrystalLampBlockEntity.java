package com.primalartifice.accretion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The Crystal Lamp's crystal (TAR's TileCrystalLamp); the lamp block drops it when broken. */
public class CrystalLampBlockEntity extends AspectBlockEntity {
    public CrystalLampBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.CRYSTAL_LAMP_BE.get(), pos, state);
    }
}
