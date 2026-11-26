package com.primalartifice.alkimium;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Alkimium Goggles of Revealing: a helmet (or Curios head item) with Thaumaturge's revealing upgrade and an 8% vis
 * discount. While sneaking, the HUD also lists the essentia and suction of the block looked at ({@code PAClient}).
 */
public class AlkimiumGogglesItem extends net.minecraft.world.item.ArmorItem implements IVisDiscountGear, ICurioItem {
    public static final int VIS_DISCOUNT = 8;

    public AlkimiumGogglesItem(net.minecraft.core.Holder<net.minecraft.world.item.ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return VIS_DISCOUNT;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.primalartifice.alkimium_goggles").withStyle(ChatFormatting.GRAY));
    }
}
