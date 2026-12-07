package com.primalartifice.mirror;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.primalartifice.PrimalArtifice;
import java.util.Collections;
import java.util.HashMap;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** The essentia every set of linked Mirrored Jars shares, kept with the overworld saved data. */
public final class MirroredJarPool extends SavedData {
    public record Contents(Optional<ResourceKey<IAspect>> aspect, int amount) {
        public static final Contents EMPTY = new Contents(Optional.empty(), 0);
        static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(IAspect.REGISTRY_KEY).optionalFieldOf("aspect").forGetter(Contents::aspect),
                Codec.INT.fieldOf("amount").forGetter(Contents::amount)).apply(i, Contents::new));

        public static Contents of(ResourceKey<IAspect> aspect, int amount) {
            return amount <= 0 || aspect == null ? EMPTY : new Contents(Optional.of(aspect), amount);
        }
    }

    private static final Codec<MirroredJarPool> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Contents.CODEC)
            .xmap(MirroredJarPool::new, p -> p.pools);
    public static final SavedData.Factory<MirroredJarPool> FACTORY = new SavedData.Factory<>(MirroredJarPool::new, MirroredJarPool::load, null);
    private static final String NAME = PrimalArtifice.MODID + "_mirrored_jars";

    private final Map<UUID, Contents> pools;
    private final Map<UUID, Set<MirroredJarBlockEntity>> loaded = new HashMap<>();

    private MirroredJarPool() {
        this(Map.of());
    }

    private MirroredJarPool(Map<UUID, Contents> pools) {
        this.pools = new HashMap<>(pools);
    }

    public static MirroredJarPool get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    private static MirroredJarPool load(CompoundTag tag, HolderLookup.Provider registries) {
        return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("pools"))
                .result().orElseGet(MirroredJarPool::new);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this)
                .result().ifPresent(t -> tag.put("pools", t));
        return tag;
    }

    public Contents get(UUID link) {
        return pools.get(link);
    }

    void attach(UUID link, MirroredJarBlockEntity jar, Contents initial) {
        loaded.computeIfAbsent(link, id -> Collections.newSetFromMap(new WeakHashMap<>())).add(jar);
        Contents shared = get(link);
        if (shared == null) {
            put(link, initial);
        } else {
            jar.receive(shared);
        }
    }

    void detach(UUID link, MirroredJarBlockEntity jar) {
        Set<MirroredJarBlockEntity> members = loaded.get(link);
        if (members != null) {
            members.remove(jar);
            if (members.isEmpty()) {
                loaded.remove(link);
            }
        }
    }

    void put(UUID link, Contents contents) {
        if (!contents.equals(pools.put(link, contents))) {
            setDirty();
            for (MirroredJarBlockEntity jar : loaded.getOrDefault(link, Set.of())) {
                jar.receive(contents);
            }
        }
    }
}
