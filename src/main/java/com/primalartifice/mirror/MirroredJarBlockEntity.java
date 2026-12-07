package com.primalartifice.mirror;

import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.primalartifice.PAComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Linked jars share their contents immediately, including reversible storage transfers. */
public class MirroredJarBlockEntity extends AbstractBlockEntityJar {
    private UUID link;
    private MirroredJarPool pool;
    private boolean needsSync;

    public MirroredJarBlockEntity(BlockPos pos, BlockState state) {
        super(PAMirror.MIRRORED_JAR_BE.get(), pos, state);
    }

    public UUID link() {
        return link;
    }

    public void setLink(UUID id) {
        detach();
        link = id;
        attach();
        setChanged();
    }

    private MirroredJarPool.Contents contents() {
        return MirroredJarPool.Contents.of(aspectKey(), amount());
    }

    private void attach() {
        if (link != null && pool == null && level instanceof ServerLevel server && !isRemoved()) {
            pool = MirroredJarPool.get(server.getServer());
            pool.attach(link, this, contents());
        }
    }

    private void detach() {
        if (pool != null) {
            pool.detach(link, this);
            pool = null;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        attach();
    }

    @Override
    public void setRemoved() {
        detach();
        super.setRemoved();
    }

    @Override
    public void setChanged() {
        if (pool != null) {
            pool.put(link, contents());
        }
        super.setChanged();
    }

    @Override
    public void setStorageContents(ResourceKey<IAspect> aspect, int amount) {
        super.setStorageContents(aspect, amount);
        if (pool != null) {
            pool.put(link, contents());
        }
    }

    void receive(MirroredJarPool.Contents shared) {
        if (!shared.equals(contents())) {
            super.setStorageContents(shared.aspect().orElse(null), shared.amount());
            needsSync = true;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MirroredJarBlockEntity jar) {
        jar.attach();
        AbstractBlockEntityJar.serverTick(level, pos, state, jar);
        if (jar.needsSync) {
            jar.needsSync = false;
            jar.replaceContents(jar.aspectKey(), jar.amount());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        detach();
        super.loadAdditional(input);
        link = input.read("link", UUIDUtil.CODEC).orElse(null);
        attach();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("link", UUIDUtil.CODEC, link);
    }

    @Override
    public void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (link != null) {
            components.set(TTDataComponents.ESSENTIA_CONTENTS.get(), null);
            components.set(PAComponents.JAR_LINK.get(), link);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        detach();
        super.applyImplicitComponents(components);
        link = components.get(PAComponents.JAR_LINK.get());
        attach();
    }
}
