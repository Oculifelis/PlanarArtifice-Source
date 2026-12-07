package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * TAR's Essentia Combiner: one essentia from the tube on its left and one from the tube on its right make the compound
 * aspect of the two (any compound made of exactly those two), which goes up into a jar or tube above. Stops on
 * redstone. Holds one of each; breaking it spills them into flux.
 */
public class AspectCombinerBlockEntity extends MachineBlockEntity implements IEssentiaTransport {
    private static final Codec<Holder<IAspect>> ASPECT = RegistryFixedCodec.create(IAspect.REGISTRY_KEY);
    private Holder<IAspect> inA;
    private Holder<IAspect> inB;
    private Holder<IAspect> output;
    private int craftingTime;

    public AspectCombinerBlockEntity(BlockPos pos, BlockState state) {
        super(PAAccretion.ASPECT_COMBINER_BE.get(), pos, state);
    }

    private static Registry<IAspect> aspects(Level level) {
        return level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
    }

    /** The compound of exactly {@code a} and {@code b}, if there is one. */
    public static Holder<IAspect> combine(Level level, Holder<IAspect> a, Holder<IAspect> b) {
        if (a == null || b == null) {
            return null;
        }
        Optional<Holder.Reference<IAspect>> found = aspects(level).holders().filter(s -> {
            var c = s.value().components();
            return c.size() == 2 && ((c.get(0).equals(a) && c.get(1).equals(b))
                    || (c.get(0).equals(b) && c.get(1).equals(a)));
        }).findFirst();
        return found.orElse(null);
    }

    /** Whether {@code a} is a component of some two-part compound. */
    public static boolean usable(Level level, Holder<IAspect> a) {
        return aspects(level).holders().anyMatch(s -> s.value().components().size() == 2 && s.value().components().contains(a));
    }

    private boolean canAccept(Holder<IAspect> type) {
        if (type == null || level == null) {
            return false;
        }
        if (inA == null && inB == null) {
            return usable(level, type);
        }
        if (inA == null || inB == null) {
            return combine(level, inA == null ? inB : inA, type) != null;
        }
        return false;
    }

    private Direction front() {
        return getBlockState().getValue(MachineBlock.Horizontal.FACING);
    }

    private Direction left() {
        return front().getClockWise();
    }

    private Direction right() {
        return front().getCounterClockWise();
    }

    @Override
    protected void serverTick(ServerLevel level) {
        Holder<IAspect> result = combine(level, inA, inB);
        boolean crafting = false;
        if (output == null && result != null) {
            if (!powered()) {
                craftingTime++;
                crafting = true;
                if (tickCounter % 10 == 0) {
                    level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 0.5F, 1.0F);
                }
            }
            if (craftingTime >= PATuning.ticks("aspect_combiner.combine_ticks")) {
                output = result;
                craftingTime = 0;
                inA = null;
                inB = null;
                sync();
            }
        }
        setActive(crafting);
        pull(level, left(), true);
        pull(level, right(), false);
        if (output != null) {
            IEssentiaConduit up = EssentiaFlowHandler.conduit(level, worldPosition.above(), Direction.DOWN);
            if (up != null && up != this && up.receivesOn(Direction.DOWN) && up.insert(output, 1, Direction.DOWN, false) == 1) {
                output = null;
                sync();
            }
        }
    }

    private void pull(ServerLevel level, Direction side, boolean a) {
        if ((a ? inA : inB) != null) {
            return;
        }
        IEssentiaConduit other = EssentiaFlowHandler.conduit(level, worldPosition.relative(side), side.getOpposite());
        if (other == null || other == this || !other.releasesOn(side.getOpposite()) || other.heldAmount(side.getOpposite()) <= 0) {
            return;
        }
        Holder<IAspect> type = other.heldAspect(side.getOpposite());
        if (canAccept(type) && other.extract(type, 1, side.getOpposite(), false) == 1) {
            if (a) {
                inA = type;
            } else {
                inB = type;
            }
            sync();
        }
    }

    @Override
    protected void onRemoved(ServerLevel level) {
        int spilled = (inA != null ? 1 : 0) + (inB != null ? 1 : 0) + (output != null ? 1 : 0);
        if (spilled > 0) {
            AuraHelper.polluteAura(level, worldPosition, spilled, true);
        }
    }

    @Override
    protected float rotorSpeed() {
        return 8F;
    }

    @Override
    protected float rotorFriction() {
        return 1F / 36F;
    }

    @Override
    public boolean isConnectable(Direction side) {
        return canInputFrom(side) || canOutputTo(side);
    }

    @Override
    public boolean canInputFrom(Direction side) {
        return side == left() || side == right();
    }

    @Override
    public boolean canOutputTo(Direction side) {
        return side == Direction.UP;
    }

    @Override
    public void setSuction(Holder<IAspect> type, int amount) {
    }

    @Override
    public Holder<IAspect> getSuctionType(Direction side) {
        return side == Direction.UP ? output : null;
    }

    @Override
    public int getSuctionAmount(Direction side) {
        return side != null && canInputFrom(side) && getEssentiaType(side) == null ? EssentiaDeviceBlockEntity.SUCTION : 0;
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction side) {
        return takeEssentia(type, amount, side, false);
    }

    @Override
    public int takeEssentia(Holder<IAspect> type, int amount, Direction side, boolean simulate) {
        if (!canOutputTo(side) || amount <= 0 || !type.equals(output)) {
            return 0;
        }
        if (!simulate) {
            output = null;
            sync();
        }
        return 1;
    }

    @Override
    public int spaceFor(Holder<IAspect> type, Direction side) {
        return canInputFrom(side) && getEssentiaType(side) == null && canAccept(type) ? 1 : 0;
    }

    @Override
    public int addEssentia(Holder<IAspect> type, int amount, Direction side) {
        if (amount <= 0 || spaceFor(type, side) == 0) {
            return 0;
        }
        if (side == left()) {
            inA = type;
        } else {
            inB = type;
        }
        sync();
        return 1;
    }

    @Override
    public Holder<IAspect> getEssentiaType(Direction side) {
        if (side == Direction.UP) {
            return output;
        }
        return side == left() ? inA : side == right() ? inB : null;
    }

    @Override
    public int getEssentiaAmount(Direction side) {
        return getEssentiaType(side) != null ? 1 : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (inA != null) {
            ASPECT.encodeStart(ops, inA).result().ifPresent(t -> tag.put("InA", t));
        }
        if (inB != null) {
            ASPECT.encodeStart(ops, inB).result().ifPresent(t -> tag.put("InB", t));
        }
        if (output != null) {
            ASPECT.encodeStart(ops, output).result().ifPresent(t -> tag.put("Output", t));
        }
        tag.putInt("CraftingTime", craftingTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        inA = tag.contains("InA") ? ASPECT.parse(ops, tag.get("InA")).result().orElse(null) : null;
        inB = tag.contains("InB") ? ASPECT.parse(ops, tag.get("InB")).result().orElse(null) : null;
        output = tag.contains("Output") ? ASPECT.parse(ops, tag.get("Output")).result().orElse(null) : null;
        craftingTime = tag.getInt("CraftingTime");
    }
}
