package com.primalartifice.accretion;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockJar;
import com.mojang.serialization.MapCodec;
import com.primalartifice.PrimalArtifice;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The Fortified Jar (from Arcane Accretions, after TAR's fortified jars): Thaumaturge's own jar (labels, braces,
 * phials, tubes, the liquid renderer, the item's fill bar) with more room and its own side and top textures. The
 * block entity is Thaumaturge's plain jar under a type of its own ({@link FortifiedJarBlockEntity}).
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

    @Override
    public int jarCapacity() {
        return capacity;
    }

    @Override
    public Identifier jarSideTexture() {
        return PrimalArtifice.id("block/jar_side_fortified");
    }

    @Override
    public Identifier jarTopTexture() {
        return PrimalArtifice.id("block/jar_top_fortified");
    }

    @Override
    protected BlockEntityType<? extends AbstractBlockEntityJar> jarType() {
        return PAAccretion.FORTIFIED_JAR_BE.get();
    }
}
