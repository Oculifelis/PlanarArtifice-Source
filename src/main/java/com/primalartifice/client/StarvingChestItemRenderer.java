package com.primalartifice.client;

import com.leclowndu93150.thaumaturge.content.device.BlockEntityHungryChest;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Draws a Starving Chest item as its chest, through the hungry chest renderer (which picks the chest's own sprite). */
public final class StarvingChestItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final Map<Block, BlockEntityHungryChest> chests = new HashMap<>();

    public StarvingChestItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return;
        }
        BlockEntityHungryChest chest = chests.computeIfAbsent(item.getBlock(),
                b -> new BlockEntityHungryChest(BlockPos.ZERO, b.defaultBlockState()));
        Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(chest, pose, buffers, light, overlay);
    }
}
