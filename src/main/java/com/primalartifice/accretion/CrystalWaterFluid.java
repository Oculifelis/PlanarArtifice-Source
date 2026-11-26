package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.content.world.crystal.BlockCrystal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * TAR's Crystal Water. A source block now and then looks at the four blocks diagonally above it: a crystal cluster
 * there that is not full grown, with at least two crystal water sources diagonally below it, grows one size, and one
 * of those sources may be used up.
 */
public abstract class CrystalWaterFluid extends BaseFlowingFluid {
    private static final int[][] DIAGONALS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    protected CrystalWaterFluid(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean isRandomlyTicking() {
        return true;
    }

    @Override
    protected void randomTick(ServerLevel level, BlockPos pos, FluidState state, RandomSource random) {
        if (!state.isSource() || random.nextFloat() >= PATuning.get("crystal_water.grow_chance")) {
            return;
        }
        for (int[] d : DIAGONALS) {
            BlockPos cluster = pos.offset(d[0], 1, d[1]);
            BlockState c = level.getBlockState(cluster);
            if (!(c.getBlock() instanceof BlockCrystal) || c.getValue(BlockCrystal.SIZE) >= Collections.max(BlockCrystal.SIZE.getPossibleValues())) {
                continue;
            }
            List<BlockPos> sources = new ArrayList<>();
            for (int[] e : DIAGONALS) {
                BlockPos below = cluster.offset(e[0], -1, e[1]);
                FluidState f = level.getFluidState(below);
                if (f.isSource() && f.getType().isSame(this)) {
                    sources.add(below);
                }
            }
            if (sources.size() < 2) {
                continue;
            }
            level.setBlock(cluster, c.setValue(BlockCrystal.SIZE, c.getValue(BlockCrystal.SIZE) + 1), Block.UPDATE_ALL);
            if (random.nextFloat() < PATuning.get("crystal_water.consume_chance")) {
                level.setBlock(sources.get(random.nextInt(sources.size())), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            return;
        }
    }

    public static class Source extends CrystalWaterFluid {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    public static class Flowing extends CrystalWaterFluid {
        public Flowing(Properties properties) {
            super(properties);
            registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }
}
