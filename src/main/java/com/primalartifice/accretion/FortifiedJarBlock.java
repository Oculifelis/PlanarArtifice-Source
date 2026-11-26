package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockJar;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The Fortified Jar (from Arcane Accretions, after TAR's fortified jars): Thaumaturge's own jar (labels, braces,
 * phials, tubes, the liquid renderer, the item's fill bar) with more room. Its side and top textures come from its
 * block model. The block entity is Thaumaturge's plain jar under a type of its own ({@link FortifiedJarBlockEntity}).
 */
public class FortifiedJarBlock extends AbstractBlockJar {
    private final int capacity;

    public FortifiedJarBlock(Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
    }

    @Override
    protected MapCodec<FortifiedJarBlock> codec() {
        return simpleCodec(p -> new FortifiedJarBlock(p, capacity));
    }

    public int jarCapacity() {
        return capacity;
    }

    @Override
    public BlockEntityType<? extends AbstractBlockEntityJar> jarType() {
        return PAAccretion.FORTIFIED_JAR_BE.get();
    }
}
