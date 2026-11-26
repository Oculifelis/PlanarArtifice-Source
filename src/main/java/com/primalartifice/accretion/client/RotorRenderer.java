package com.primalartifice.accretion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.primalartifice.accretion.MachineBlock;
import com.primalartifice.accretion.MachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Spins a machine's rotor (TAR's TESR parts) about the block's vertical axis; for the bore the axis follows its
 * facing. The rotor is a standalone block model ({@code block/<name>_rotor}).
 */
public final class RotorRenderer<T extends MachineBlockEntity> implements BlockEntityRenderer<T> {
    private final BlockRenderDispatcher blocks;
    private final ModelResourceLocation model;

    public RotorRenderer(BlockEntityRendererProvider.Context context, String name) {
        this.blocks = context.getBlockRenderDispatcher();
        this.model = AccretionClient.rotorModel(name);
    }

    @Override
    public void render(T be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        BakedModel rotor = Minecraft.getInstance().getModelManager().getModel(model);
        Direction facing = be.getBlockState().hasProperty(MachineBlock.Directional.FACING)
                ? be.getBlockState().getValue(MachineBlock.Directional.FACING) : Direction.UP;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(facing.getRotation());
        pose.mulPose(Axis.YN.rotationDegrees(be.rotor(partialTicks)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, rotor,
                1F, 1F, 1F, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, Sheets.cutoutBlockSheet());
        pose.popPose();
    }
}
