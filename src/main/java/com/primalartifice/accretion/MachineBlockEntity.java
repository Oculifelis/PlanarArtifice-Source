package com.primalartifice.accretion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A TAR machine: ticks on the server, stops on redstone (as all of TAR's do), and may react to a right-click.
 * {@link #active} is synced so the client can spin the rotor (TAR's FrictionRotator: it speeds up while working and
 * coasts to a stop after).
 */
public abstract class MachineBlockEntity extends DeviceBlockEntity {
    protected boolean active;
    private float rotor;
    private float prevRotor;
    private float speed;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        rotor = prevRotor = (pos.hashCode() & 0xFF) * 360F / 256F;
    }

    protected abstract void serverTick(ServerLevel level);

    /** Right-click with a stack (possibly empty); PASS_TO_DEFAULT_BLOCK_INTERACTION lets the block do its default. */
    public ItemInteractionResult use(Player player, InteractionHand hand, ItemStack stack) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Things to drop or spill when the block goes. */
    protected void onRemoved(ServerLevel level) {
    }

    /** Top rotor speed in degrees a tick, and how much of the gap it closes each tick. */
    protected float rotorSpeed() {
        return 12F;
    }

    protected float rotorFriction() {
        return 0.05F;
    }

    protected boolean powered() {
        return level != null && level.hasNeighborSignal(worldPosition);
    }

    protected void setActive(boolean value) {
        if (active != value) {
            active = value;
            sync();
        }
    }

    public float rotor(float partialTicks) {
        return prevRotor + (rotor - prevRotor) * partialTicks;
    }

    final void tickServer() {
        if (level instanceof ServerLevel server) {
            tickCounter++;
            serverTick(server);
        }
    }

    final void tickClient() {
        speed += ((active ? rotorSpeed() : 0) - speed) * rotorFriction();
        prevRotor = rotor;
        rotor += speed;
        if (rotor >= 360F) {
            rotor -= 360F;
            prevRotor -= 360F;
        }
    }

    /** Called by the block when it is replaced by another block. */
    final void removed() {
        if (level instanceof ServerLevel server) {
            onRemoved(server);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Active", active);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        active = tag.getBoolean("Active");
    }
}
