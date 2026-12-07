package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.essentia.jar.JarItem;
import com.leclowndu93150.thaumaturge.content.essentia.storage.SingleAspectItemStorage;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.primalartifice.PARegistry;
import com.primalartifice.PrimalArtifice;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The accretion machines, folded in from Arcane Accretions (itself after Thaumic Additions: Reconstructed): Crystal
 * Blocks, Crystal Water, the Crystal Lamp, the Crystal Bore, the Essentia Combiner, the Aura Charger and the Fortified
 * Jar. Their numbers come from {@link PATuning}.
 */
public final class PAAccretion {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, PrimalArtifice.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, PrimalArtifice.MODID);

    // Crystal Block: nine vis crystals of one aspect, an infusion stabiliser. The tab lists one per aspect.
    public static final DeferredBlock<CrystalBlock> CRYSTAL_BLOCK = PARegistry.BLOCKS.registerBlock("crystal_block", CrystalBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(0.5F).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 6));
    public static final DeferredItem<CrystalBlockItem> CRYSTAL_BLOCK_ITEM = PARegistry.ITEMS.register("crystal_block",
            () -> new CrystalBlockItem(CRYSTAL_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalBlockEntity>> CRYSTAL_BLOCK_BE =
            PARegistry.BLOCK_ENTITIES.register("crystal_block", () -> BlockEntityType.Builder.of(CrystalBlockEntity::new, CRYSTAL_BLOCK.get()).build(null));

    // Fortified Jar: Thaumaturge's jar with room for 1000.
    public static final int FORTIFIED_JAR_CAPACITY = 1000;
    public static final DeferredBlock<FortifiedJarBlock> FORTIFIED_JAR = PARegistry.BLOCKS.registerBlock("fortified_jar",
            p -> new FortifiedJarBlock(p, FORTIFIED_JAR_CAPACITY), BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredItem<JarItem> FORTIFIED_JAR_ITEM = PARegistry.item("fortified_jar",
            p -> new JarItem(FORTIFIED_JAR.get(), p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FortifiedJarBlockEntity>> FORTIFIED_JAR_BE =
            PARegistry.BLOCK_ENTITIES.register("fortified_jar", () -> BlockEntityType.Builder.of(FortifiedJarBlockEntity::new, FORTIFIED_JAR.get()).build(null));

    // Crystal Water: grows crystal clusters standing diagonally over two of its sources.
    public static final DeferredHolder<FluidType, FluidType> CRYSTAL_WATER_TYPE = FLUID_TYPES.register("crystal_water",
            () -> new FluidType(FluidType.Properties.create().descriptionId("block.primalartifice.crystal_water").canDrown(true)
                    .canSwim(true).canExtinguish(true).supportsBoating(true).lightLevel(4)));
    public static final DeferredHolder<Fluid, CrystalWaterFluid.Source> CRYSTAL_WATER = FLUIDS.register("crystal_water",
            () -> new CrystalWaterFluid.Source(crystalWater()));
    public static final DeferredHolder<Fluid, CrystalWaterFluid.Flowing> CRYSTAL_WATER_FLOWING = FLUIDS.register("flowing_crystal_water",
            () -> new CrystalWaterFluid.Flowing(crystalWater()));
    public static final DeferredBlock<LiquidBlock> CRYSTAL_WATER_BLOCK = PARegistry.BLOCKS.registerBlock("crystal_water",
            p -> new LiquidBlock(CRYSTAL_WATER.get(), p), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).replaceable().noCollission()
                    .strength(100F).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY).lightLevel(s -> 4));
    public static final DeferredItem<BucketItem> CRYSTAL_WATER_BUCKET = PARegistry.item("crystal_water_bucket",
            p -> new BucketItem(CRYSTAL_WATER.get(), p.craftRemainder(Items.BUCKET).stacksTo(1)));

    // Machines.
    public static final DeferredBlock<MachineBlock.Directional> CRYSTAL_BORE = PARegistry.block("crystal_bore",
            p -> new MachineBlock.Directional(p, PAAccretion.CRYSTAL_BORE_BE), PAAccretion::machine, Rarity.UNCOMMON);
    public static final DeferredBlock<MachineBlock.Horizontal> ASPECT_COMBINER = PARegistry.block("aspect_combiner",
            p -> new MachineBlock.Horizontal(p, PAAccretion.ASPECT_COMBINER_BE),
            p -> p.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion(), Rarity.UNCOMMON);
    public static final DeferredBlock<MachineBlock> AURA_CHARGER = PARegistry.block("aura_charger",
            p -> new MachineBlock(p, PAAccretion.AURA_CHARGER_BE), PAAccretion::machine, Rarity.RARE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalBoreBlockEntity>> CRYSTAL_BORE_BE =
            PARegistry.BLOCK_ENTITIES.register("crystal_bore", () -> BlockEntityType.Builder.of(CrystalBoreBlockEntity::new, CRYSTAL_BORE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AspectCombinerBlockEntity>> ASPECT_COMBINER_BE =
            PARegistry.BLOCK_ENTITIES.register("aspect_combiner", () -> BlockEntityType.Builder.of(AspectCombinerBlockEntity::new, ASPECT_COMBINER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AuraChargerBlockEntity>> AURA_CHARGER_BE =
            PARegistry.BLOCK_ENTITIES.register("aura_charger", () -> BlockEntityType.Builder.of(AuraChargerBlockEntity::new, AURA_CHARGER.get()).build(null));

    public static final DeferredBlock<CrystalLampBlock> CRYSTAL_LAMP = PARegistry.block("crystal_lamp", CrystalLampBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).lightLevel(s -> s.getValue(CrystalLampBlock.ENABLED) ? 12 : 0),
            Rarity.COMMON);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalLampBlockEntity>> CRYSTAL_LAMP_BE =
            PARegistry.BLOCK_ENTITIES.register("crystal_lamp", () -> BlockEntityType.Builder.of(CrystalLampBlockEntity::new, CRYSTAL_LAMP.get()).build(null));

    /** Set by the client: its level's registries on the render thread (scan values resolve praecantatio there). */
    public static Supplier<HolderLookup.Provider> clientRegistries = () -> null;

    private PAAccretion() {
    }

    /** Loads this class (so its entries join the registers) and hooks its events. */
    public static void init(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
        bus.addListener(PAAccretion::registerCapabilities);
        PATuning.register(bus);
        PARegistry.TAB_EXTRAS.add((params, out) -> params.holders().lookup(IAspect.REGISTRY_KEY)
                .ifPresent(reg -> reg.listElements().forEach(a -> out.accept(CrystalBlockItem.of(a)))));
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, ASPECT_COMBINER_BE.get(), (be, side) -> be);
        event.registerBlockEntity(EssentiaCapabilities.CONDUIT, ASPECT_COMBINER_BE.get(), (be, side) -> be);
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, AURA_CHARGER_BE.get(), (be, side) -> be);
        event.registerBlockEntity(EssentiaCapabilities.CONDUIT, AURA_CHARGER_BE.get(), (be, side) -> be);
        EssentiaCapabilities.registerConduit(event, FORTIFIED_JAR_BE.get(), (be, side) -> side == null || be.connectsOn(side) ? be : null);
        event.registerBlockEntity(EssentiaCapabilities.STORAGE, FORTIFIED_JAR_BE.get(), (be, side) -> side != null && be.connectsOn(side) ? be.storage(side) : null);
        event.registerBlockEntity(AspectCapabilities.CONTAINER, FORTIFIED_JAR_BE.get(), (be, side) -> be);
        event.registerItem(EssentiaCapabilities.CONTAINER, (stack, v) -> ComponentEssentia.jar(stack), FORTIFIED_JAR_ITEM.get());
        event.registerItem(EssentiaCapabilities.ITEM_STORAGE,
                (stack, v) -> new SingleAspectItemStorage(stack, ComponentEssentia::jar, FORTIFIED_JAR_CAPACITY, false), FORTIFIED_JAR_ITEM.get());
        event.registerItem(EssentiaCapabilities.CONTAINER, (stack, v) -> stack.has(TTDataComponents.CRYSTAL_ASPECT.get()) ? crystalBlockScan(stack) : null,
                CRYSTAL_BLOCK_ITEM.get());
    }

    /**
     * A Crystal Block scans as 6 of its own aspect + praecantatio 2. Thaumaturge's per-stack aspect lookup asks this
     * item capability before its per-item table, as for its own vis crystals.
     */
    private static IItemEssentia crystalBlockScan(ItemStack stack) {
        AspectInstance a = stack.get(TTDataComponents.CRYSTAL_ASPECT.get());
        Holder<IAspect> praecantatio = holder(TTAspects.PRAECANTATIO);
        AspectList list = AspectList.of(a.withAmount(6));
        if (praecantatio != null) {
            list = list.add(praecantatio, 2);
        }
        AspectList aspects = list;
        return new IItemEssentia() {
            @Override
            public AspectList getAspects() {
                return aspects;
            }

            @Override
            public void setAspects(AspectList ignored) {
                // A scan value, not a container: nothing is stored.
            }
        };
    }

    private static Holder<IAspect> holder(ResourceKey<IAspect> key) {
        HolderLookup.Provider r = clientRegistries.get();
        if (r == null) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            r = server == null ? null : server.registryAccess();
        }
        return r == null ? null : r.lookup(IAspect.REGISTRY_KEY).flatMap(l -> l.get(key)).<Holder<IAspect>>map(h -> h).orElse(null);
    }

    public static Component aspectName(Holder<IAspect> aspect) {
        ResourceLocation id = aspect.unwrapKey().map(ResourceKey::location).orElse(ResourceLocation.fromNamespaceAndPath("thaumaturge", aspect.value().tag()));
        return Component.translatable("aspect." + id.getNamespace() + "." + id.getPath());
    }

    private static BlockBehaviour.Properties machine(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion();
    }

    private static BaseFlowingFluid.Properties crystalWater() {
        return new BaseFlowingFluid.Properties(CRYSTAL_WATER_TYPE, CRYSTAL_WATER, CRYSTAL_WATER_FLOWING).block(CRYSTAL_WATER_BLOCK)
                .bucket(CRYSTAL_WATER_BUCKET);
    }
}
