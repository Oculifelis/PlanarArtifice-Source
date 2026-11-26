package com.primalartifice.accretion.client;

import com.leclowndu93150.thaumaturge.client.render.blockentity.JarRenderer;
import com.primalartifice.PrimalArtifice;
import com.primalartifice.accretion.AspectBlockEntity;
import com.primalartifice.accretion.PAAccretion;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

/** Client side of the accretion machines: rotors, the jar, crystal tints and the Crystal Water look. */
public final class AccretionClient {
    private AccretionClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(AccretionClient::renderers);
        modBus.addListener(AccretionClient::fluids);
        modBus.addListener((RegisterColorHandlersEvent.BlockTintSources e) ->
                e.register(List.of(new CrystalTint()), PAAccretion.CRYSTAL_BLOCK.get(), PAAccretion.CRYSTAL_LAMP.get()));
        PAAccretion.clientRegistries = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.isSameThread() && mc.level != null ? mc.level.registryAccess() : null;
        };
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(PAAccretion.FORTIFIED_JAR_BE.get(), JarRenderer::new);
        e.registerBlockEntityRenderer(PAAccretion.CRYSTAL_BORE_BE.get(), c -> new RotorRenderer<>(c, "crystal_bore"));
        e.registerBlockEntityRenderer(PAAccretion.ASPECT_COMBINER_BE.get(), c -> new RotorRenderer<>(c, "aspect_combiner"));
        e.registerBlockEntityRenderer(PAAccretion.AURA_CHARGER_BE.get(), c -> new RotorRenderer<>(c, "aura_charger"));
    }

    private static void fluids(RegisterFluidModelsEvent e) {
        Identifier still = PrimalArtifice.id("block/crystal_water_still");
        e.register(new FluidModel.Unbaked(new Material(still),
                new Material(PrimalArtifice.id("block/crystal_water_flow")), new Material(Identifier.withDefaultNamespace("block/water_overlay")),
                FluidTintSources.constant(0xFFFFFFFF), FluidTextures.macroStill(still)),
                PAAccretion.CRYSTAL_WATER, PAAccretion.CRYSTAL_WATER_FLOWING);
    }

    /** Crystal Blocks and the Crystal Lamp take their aspect's colour. */
    public static final class CrystalTint implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return -1;
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter getter, BlockPos pos) {
            if (getter.getBlockEntity(pos) instanceof AspectBlockEntity be && be.aspect() != null) {
                return ARGB.opaque(be.aspect().value().color());
            }
            return -1;
        }
    }
}
