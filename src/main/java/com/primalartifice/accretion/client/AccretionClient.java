package com.primalartifice.accretion.client;

import com.leclowndu93150.thaumaturge.client.color.CrystalAspectTint;
import com.leclowndu93150.thaumaturge.client.model.JarItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.client.render.blockentity.JarRenderer;
import com.primalartifice.PrimalArtifice;
import com.primalartifice.accretion.AspectBlockEntity;
import com.primalartifice.accretion.PAAccretion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client side of the accretion machines: rotors, the jar, crystal tints and the Crystal Water look. */
public final class AccretionClient {
    static final String[] ROTORS = {"crystal_bore", "aspect_combiner", "aura_charger"};

    private AccretionClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(AccretionClient::renderers);
        modBus.addListener(AccretionClient::extensions);
        modBus.addListener((ModelEvent.RegisterAdditional e) -> {
            for (String name : ROTORS) {
                e.register(rotorModel(name));
            }
        });
        modBus.addListener((RegisterColorHandlersEvent.Block e) -> e.register((state, getter, pos, tint) -> {
            if (getter != null && pos != null && getter.getBlockEntity(pos) instanceof AspectBlockEntity be && be.aspect() != null) {
                return 0xFF000000 | be.aspect().value().color();
            }
            return -1;
        }, PAAccretion.CRYSTAL_BLOCK.get(), PAAccretion.CRYSTAL_LAMP.get()));
        CrystalAspectTint tint = new CrystalAspectTint();
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> e.register(tint::getColor, PAAccretion.CRYSTAL_BLOCK_ITEM.get()));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(AccretionClient::layers));
        PAAccretion.clientRegistries = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.isSameThread() && mc.level != null ? mc.level.registryAccess() : null;
        };
    }

    static ModelResourceLocation rotorModel(String name) {
        return ModelResourceLocation.standalone(PrimalArtifice.id("block/" + name + "_rotor"));
    }

    @SuppressWarnings("deprecation")
    private static void layers() {
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.CRYSTAL_BORE.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.ASPECT_COMBINER.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.AURA_CHARGER.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.CRYSTAL_LAMP.get(), RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.CRYSTAL_WATER.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(PAAccretion.CRYSTAL_WATER_FLOWING.get(), RenderType.translucent());
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(PAAccretion.FORTIFIED_JAR_BE.get(), JarRenderer::new);
        e.registerBlockEntityRenderer(PAAccretion.CRYSTAL_BORE_BE.get(), c -> new RotorRenderer<>(c, "crystal_bore"));
        e.registerBlockEntityRenderer(PAAccretion.ASPECT_COMBINER_BE.get(), c -> new RotorRenderer<>(c, "aspect_combiner"));
        e.registerBlockEntityRenderer(PAAccretion.AURA_CHARGER_BE.get(), c -> new RotorRenderer<>(c, "aura_charger"));
    }

    private static void extensions(RegisterClientExtensionsEvent e) {
        ResourceLocation still = PrimalArtifice.id("block/crystal_water_still");
        ResourceLocation flow = PrimalArtifice.id("block/crystal_water_flow");
        ResourceLocation overlay = ResourceLocation.withDefaultNamespace("block/water_overlay");
        e.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flow;
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return overlay;
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }
        }, PAAccretion.CRYSTAL_WATER_TYPE.get());
        e.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new JarItemSpecialRenderer();
                }
                return renderer;
            }
        }, PAAccretion.FORTIFIED_JAR_ITEM.get());
    }
}
