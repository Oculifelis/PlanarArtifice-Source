package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * TAR's Aura Charger: takes auram through a tube from below (10 at most) and, while the chunk's vis is under 2.5 times
 * its base, turns one auram into 10 vis every 100 ticks. Stops on redstone; breaking it spills the auram into flux.
 */
public class AuraChargerBlockEntity extends EssentiaDeviceBlockEntity {
    private static final List<Direction> FACES = List.of(Direction.DOWN);
    private int amount;

    public AuraChargerBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.AURA_CHARGER_BE.get(), pos, state);
    }

    private Holder<IAspect> auram() {
        return level == null ? null : level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY).getHolder(TTAspects.AURAM).<Holder<IAspect>>map(h -> h).orElse(null);
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (powered()) {
            setActive(false);
            return;
        }
        float base = AuraHelper.getAuraBase(level, worldPosition);
        if (amount > 0 && AuraHelper.getVis(level, worldPosition) < base * PATuning.get("aura_charger.max_aura")) {
            setActive(true);
            if (tickCounter % PATuning.ticks("aura_charger.charge_ticks") == 0) {
                AuraHelper.addVis(level, worldPosition, (float) PATuning.get("aura_charger.vis_per_essentia"));
                amount--;
                sync();
            }
            if (tickCounter % 5 == 0) {
                level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                        1, 0.4, 0.1, 0.4, 0.03);
            }
        } else {
            setActive(false);
        }
        fill(FACES, false);
    }

    @Override
    protected void onRemoved(ServerLevel level) {
        if (amount > 0) {
            AuraHelper.polluteAura(level, worldPosition, amount, true);
        }
    }

    @Override
    protected float rotorSpeed() {
        return 10F;
    }

    @Override
    protected boolean acceptsFace(Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    protected Holder<IAspect> wantedOn(Direction face) {
        return auram();
    }

    @Override
    protected int roomFor(Direction face) {
        return (int) PATuning.get("aura_charger.capacity") - amount;
    }

    @Override
    protected int store(Holder<IAspect> aspect, int amount, Direction face) {
        int fits = Math.min(amount, roomFor(face));
        this.amount += fits;
        return amount - fits;
    }

    @Override
    public Holder<IAspect> getEssentiaType(Direction side) {
        return amount > 0 ? auram() : null;
    }

    @Override
    public int getEssentiaAmount(Direction side) {
        return amount;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Amount", amount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amount = tag.getInt("Amount");
    }
}
