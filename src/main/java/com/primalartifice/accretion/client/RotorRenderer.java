package com.primalartifice.accretion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.primalartifice.PrimalArtifice;
import com.primalartifice.accretion.MachineBlock;
import com.primalartifice.accretion.MachineBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Spins a machine's rotor (TAR's TESR parts) about the block's vertical axis; for the bore the axis follows its
 * facing. The rotor is a block model ({@code block/<name>_rotor}) drawn through a stand-in item model of that name.
 */
public final class RotorRenderer<T extends MachineBlockEntity> implements BlockEntityRenderer<T, RotorRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState rotor = new ItemStackRenderState();
        float angle;
        Direction facing = Direction.UP;
    }

    private final ItemModelResolver items;
    private final String name;
    // Made on first use: renderers are built during the resource reload, before item components are bound.
    private @Nullable ItemStack stand;

    public RotorRenderer(BlockEntityRendererProvider.Context context, String name) {
        this.items = context.itemModelResolver();
        this.name = name;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T be, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, crumbling);
        state.rotor.clear();
        if (be.getLevel() == null) {
            return;
        }
        if (stand == null) {
            stand = new ItemStack(Items.STICK);
            stand.set(DataComponents.ITEM_MODEL, PrimalArtifice.id(name + "_rotor"));
        }
        items.updateForTopItem(state.rotor, stand, ItemDisplayContext.NONE, be.getLevel(), null, 0);
        state.angle = be.rotor(partialTicks);
        state.facing = be.getBlockState().hasProperty(MachineBlock.Directional.FACING)
                ? be.getBlockState().getValue(MachineBlock.Directional.FACING) : Direction.UP;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.rotor.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(state.facing.getRotation());
        pose.mulPose(Axis.YN.rotationDegrees(state.angle));
        state.rotor.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
