package com.primalartifice.mirror;

import com.leclowndu93150.thaumaturge.content.essentia.jar.JarItem;
import com.primalartifice.PAComponents;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntityAlembic;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Sneak-use in the air to clear the item link. */
public class MirroredJarItem extends JarItem {
    public MirroredJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getItemInHand().has(PAComponents.JAR_LINK.get())
                && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BlockEntityAlembic) {
            return place(new net.minecraft.world.item.context.BlockPlaceContext(context));
        }
        return super.useOn(context);
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !stack.has(PAComponents.JAR_LINK.get())) {
            return super.use(level, player, hand);
        }
        if (!level.isClientSide()) {
            stack.remove(TTDataComponents.ESSENTIA_CONTENTS.get());
            stack.remove(PAComponents.JAR_LINK.get());
            player.displayClientMessage(Component.translatable("primalartifice.mirrored_jar.cleared"), true);
        }
        return net.minecraft.world.InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(stack.has(PAComponents.JAR_LINK.get())
                ? "tooltip.primalartifice.mirrored_jar.linked" : "tooltip.primalartifice.mirrored_jar.unlinked").withStyle(ChatFormatting.GRAY));
    }
}
