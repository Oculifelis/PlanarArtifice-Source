package com.primalartifice.mixin.client;

import com.leclowndu93150.thaumaturge.client.render.blockentity.HungryChestRenderer;
import com.leclowndu93150.thaumaturge.content.device.BlockEntityHungryChest;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Thaumaturge draws every hungry chest with one sprite. A Primal Artifice chest (a Starving Chest) is drawn with
 * {@code primalartifice:entity/chest/<block id>} instead.
 */
@Mixin(HungryChestRenderer.class)
public abstract class HungryChestRendererMixin {
    @ModifyExpressionValue(method = "render(Lcom/leclowndu93150/thaumaturge/content/device/BlockEntityHungryChest;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETSTATIC,
                    target = "Lcom/leclowndu93150/thaumaturge/client/render/blockentity/HungryChestRenderer;MATERIAL:Lnet/minecraft/client/resources/model/Material;"))
    private Material primalartifice$material(Material original, @Local(argsOnly = true) BlockEntityHungryChest chest) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(chest.getBlockState().getBlock());
        if (id.getNamespace().equals("primalartifice")) {
            return new Material(Sheets.CHEST_SHEET, id.withPrefix("entity/chest/"));
        }
        return original;
    }
}
