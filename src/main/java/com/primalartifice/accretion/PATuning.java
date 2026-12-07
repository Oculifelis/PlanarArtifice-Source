package com.primalartifice.accretion;

import com.google.gson.JsonElement;
import com.primalartifice.PrimalArtifice;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/**
 * The accretion machines' numbers. Read from {@code data/<ns>/primalartifice/tuning/*.json}, a flat object
 * {@code {"crystal_bore.mine_ticks": 100}}; files merge in load order, unknown keys are logged and skipped.
 */
public final class PATuning {
    public static final Map<String, Double> DEFAULTS = new LinkedHashMap<>();

    static {
        // Crystal Bore: drains vis_per_tick from the aura; every mine_ticks takes one size off the cluster it faces.
        DEFAULTS.put("crystal_bore.vis_per_tick", 0.02);
        DEFAULTS.put("crystal_bore.mine_ticks", 100.0);
        // Essentia Combiner: two components in, one compound out after combine_ticks.
        DEFAULTS.put("aspect_combiner.combine_ticks", 100.0);
        // Aura Charger: every charge_ticks, 1 auram gives vis_per_essentia vis while the chunk is under max_aura x base.
        DEFAULTS.put("aura_charger.charge_ticks", 100.0);
        DEFAULTS.put("aura_charger.vis_per_essentia", 10.0);
        DEFAULTS.put("aura_charger.max_aura", 2.5);
        DEFAULTS.put("aura_charger.capacity", 10.0);
        // Crystal Water: chance per random tick that a source looks for clusters to grow; chance a source is used up.
        DEFAULTS.put("crystal_water.grow_chance", 0.25);
        DEFAULTS.put("crystal_water.consume_chance", 0.5);
    }

    private static volatile Map<String, Double> values = Map.of();

    private PATuning() {
    }

    public static double get(String key) {
        Double v = values.get(key);
        return v != null ? v : DEFAULTS.getOrDefault(key, 0.0);
    }

    public static int ticks(String key) {
        return Math.max(1, (int) get(key));
    }

    public static void register(IEventBus modBus) {
        // AddServerReloadListenersEvent is a game event, not a mod-bus event.
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent e) -> e.addListener(PrimalArtifice.id("tuning"), new Listener()));
    }

    static final class Listener extends SimpleJsonResourceReloadListener<JsonElement> {
        Listener() {
            super(ExtraCodecs.JSON, FileToIdConverter.json("primalartifice/tuning"));
        }

        @Override
        protected void apply(Map<Identifier, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
            Map<String, Double> next = new LinkedHashMap<>();
            new java.util.TreeMap<>(files).forEach((file, json) -> {
                if (!json.isJsonObject()) {
                    PrimalArtifice.LOG.error("Primal Artifice tuning {}: not an object (skipped)", file);
                    return;
                }
                json.getAsJsonObject().entrySet().forEach(e -> {
                    if (!DEFAULTS.containsKey(e.getKey()) || !e.getValue().isJsonPrimitive() || !e.getValue().getAsJsonPrimitive().isNumber()) {
                        PrimalArtifice.LOG.error("Primal Artifice tuning {}: unknown or non-numeric '{}' (skipped)", file, e.getKey());
                    } else {
                        double value = e.getValue().getAsDouble();
                        if (!Double.isFinite(value) || value < 0 || value > Float.MAX_VALUE
                                || (e.getKey().endsWith("_chance") && value > 1)) {
                            PrimalArtifice.LOG.error("Primal Artifice tuning {}: invalid value for '{}' (skipped)", file, e.getKey());
                        } else {
                            next.put(e.getKey(), value);
                        }
                    }
                });
            });
            values = Map.copyOf(next);
        }
    }
}
