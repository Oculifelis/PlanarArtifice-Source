package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import com.leclowndu93150.thaumaturge.content.world.crystal.BlockCrystal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * TAR's Crystal Bore: points at a crystal cluster and, on aura vis, mines it one size at a time without breaking it
 * (it stops at the smallest). Each crystal goes into the inventory behind the bore, or is thrown out behind it.
 */
public class CrystalBoreBlockEntity extends MachineBlockEntity {
    private int boring;

    public CrystalBoreBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.CRYSTAL_BORE_BE.get(), pos, state);
    }

    private Direction facing() {
        return getBlockState().getValue(MachineBlock.Directional.FACING);
    }

    @Override
    protected void serverTick(ServerLevel level) {
        Direction face = facing();
        BlockPos target = worldPosition.relative(face);
        BlockState cluster = level.getBlockState(target);
        float vis = (float) PATuning.get("crystal_bore.vis_per_tick");
        if (powered() || !(cluster.getBlock() instanceof BlockCrystal crystal) || cluster.getValue(BlockCrystal.SIZE) < 1
                || AuraHelper.drainVis(level, worldPosition, vis, true) < vis) {
            setActive(false);
            return;
        }
        setActive(true);
        AuraHelper.drainVis(level, worldPosition, vis, false);
        if (tickCounter % 3 == 0) {
            level.sendParticles(ParticleTypes.ENCHANT, target.getX() + 0.5 - face.getStepX() * 0.4, target.getY() + 0.5 - face.getStepY() * 0.4,
                    target.getZ() + 0.5 - face.getStepZ() * 0.4, 2, 0.15, 0.15, 0.15, 0.2);
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.15F, 1.6F);
        }
        if (++boring < PATuning.ticks("crystal_bore.mine_ticks")) {
            return;
        }
        boring = 0;
        level.setBlock(target, cluster.setValue(BlockCrystal.SIZE, cluster.getValue(BlockCrystal.SIZE) - 1), Block.UPDATE_ALL);
        level.playSound(null, target, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.3F, 0.8F);
        Holder<IAspect> aspect = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).getOrThrow(crystal.aspect());
        output(level, face.getOpposite(), EssentiaCrystalAccess.create(aspect, 1));
    }

    private void output(ServerLevel level, Direction back, ItemStack stack) {
        ResourceHandler<ItemResource> behind = level.getCapability(Capabilities.Item.BLOCK, worldPosition.relative(back), back.getOpposite());
        if (behind != null) {
            stack = ItemUtil.insertItemReturnRemaining(behind, stack, false, null);
        }
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity e = new ItemEntity(level, worldPosition.getX() + 0.5 + back.getStepX() * 0.6, worldPosition.getY() + 0.5 + back.getStepY() * 0.6,
                worldPosition.getZ() + 0.5 + back.getStepZ() * 0.6, stack);
        double push = level.getRandom().nextDouble() * 0.35;
        e.setDeltaMovement(back.getStepX() * push, back.getStepY() * push, back.getStepZ() * push);
        level.addFreshEntity(e);
    }

    @Override
    protected float rotorSpeed() {
        return 15F;
    }
}
