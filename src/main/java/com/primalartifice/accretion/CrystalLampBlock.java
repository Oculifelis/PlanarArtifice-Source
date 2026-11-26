package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.taint.item.ItemEssentiaCrystal;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * TAR's Crystal Lamp: right-click a vis crystal into it (the old one pops out) and it glows in that aspect's colour;
 * sneak-right-click with an empty hand takes the crystal back. Redstone turns it off.
 */
public class CrystalLampBlock extends BaseEntityBlock {
    public static final MapCodec<CrystalLampBlock> CODEC = simpleCodec(CrystalLampBlock::new);
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    public CrystalLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ENABLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ENABLED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrystalLampBlockEntity(pos, state);
    }

    public static ItemStack crystal(Holder<IAspect> aspect) {
        ItemStack stack = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get());
        stack.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(aspect, 1));
        return stack;
    }

    /** Lit while it holds a crystal and gets no redstone. */
    public static void refresh(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CrystalLampBlock && level.getBlockEntity(pos) instanceof CrystalLampBlockEntity be) {
            boolean on = be.aspect() != null && !level.hasNeighborSignal(pos);
            if (state.getValue(ENABLED) != on) {
                level.setBlock(pos, state.setValue(ENABLED, on), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystalLampBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean done = false;
        if (be.aspect() != null && player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                if (!player.getAbilities().instabuild) {
                    popResource(level, pos, crystal(be.aspect()));
                }
                be.clearAspect();
            }
            done = true;
        }
        Holder<IAspect> aspect = stack.is(TTItems.ESSENTIA_CRYSTAL.get()) ? ItemEssentiaCrystal.aspectOf(stack) : null;
        if (aspect != null) {
            if (!level.isClientSide()) {
                Holder<IAspect> previous = be.aspect();
                be.setAspect(aspect);
                if (!player.getAbilities().instabuild) {
                    if (previous != null) {
                        popResource(level, pos, crystal(previous));
                    }
                    stack.shrink(1);
                }
            }
            done = true;
        }
        if (!done) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            level.playSound(null, pos, TTSounds.CRYSTAL.get(), SoundSource.BLOCKS, 0.5F, 0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
            refresh(level, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, fromPos, movedByPiston);
        if (!level.isClientSide()) {
            refresh(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof CrystalLampBlockEntity be
                && be.aspect() != null) {
            popResource(level, pos, crystal(be.aspect()));
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
