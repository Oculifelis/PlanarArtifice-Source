package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block entity that holds one aspect (TAR's TileCrystalBlock, the vis crop's and the Crystal Lamp's aspect). It travels
 * as the item's {@code thaumaturge:crystal_aspect}, and the client re-renders (the tint) when it changes.
 */
public abstract class AspectBlockEntity extends BlockEntity {
    private AspectInstance aspect;

    protected AspectBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public AspectInstance aspectInstance() {
        return aspect;
    }

    /** Clears the aspect (the Crystal Lamp emptied). */
    public void clearAspect() {
        aspect = null;
        changed();
    }

    /** Called after the aspect changes on the server, before the client update. */
    protected void onAspectChanged() {
    }

    private void changed() {
        setChanged();
        onAspectChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public Holder<IAspect> aspect() {
        return aspect == null ? null : aspect.aspect();
    }

    public void setAspect(Holder<IAspect> aspect) {
        this.aspect = new AspectInstance(aspect, 1);
        changed();
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        aspect = components.get(TTDataComponents.CRYSTAL_ASPECT.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (aspect != null) {
            components.set(TTDataComponents.CRYSTAL_ASPECT.get(), aspect);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("aspect");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (aspect != null) {
            AspectInstance.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), aspect).result()
                    .ifPresent(t -> tag.put("aspect", t));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        aspect = tag.contains("aspect")
                ? AspectInstance.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("aspect")).result().orElse(null)
                : null;
        if (level != null && level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
