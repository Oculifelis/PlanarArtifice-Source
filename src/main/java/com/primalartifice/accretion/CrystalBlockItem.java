package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** "Crystal Block (Ignis)": the aspect rides in {@code thaumaturge:crystal_aspect}, as on a vis crystal. */
public class CrystalBlockItem extends BlockItem {
    public CrystalBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack of(Holder<IAspect> aspect) {
        ItemStack stack = new ItemStack(PAAccretion.CRYSTAL_BLOCK_ITEM.get());
        stack.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(aspect, 1));
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        AspectInstance a = stack.get(TTDataComponents.CRYSTAL_ASPECT.get());
        return a == null ? super.getName(stack) : Component.translatable("block.primalartifice.crystal_block.of", PAAccretion.aspectName(a.aspect()));
    }
}
