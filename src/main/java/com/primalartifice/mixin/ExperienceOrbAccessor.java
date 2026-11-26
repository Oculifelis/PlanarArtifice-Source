package com.primalartifice.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** ExperienceOrb's value has no setter on 1.21.1; the Mirromirous Headband keeps half of each orb back. */
@Mixin(ExperienceOrb.class)
public interface ExperienceOrbAccessor {
    @Accessor("value")
    void primalartifice$setValue(int value);
}
