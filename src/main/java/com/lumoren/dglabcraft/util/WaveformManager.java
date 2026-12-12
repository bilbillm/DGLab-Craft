package com.lumoren.dglabcraft.util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.lumoren.dglabcraft.feedback.DamageTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Built-in defaults plus one immutable replacement map per resource reload. */
public final class WaveformManager implements ResourceManagerReloadListener {
    private static final Logger LOG = LoggerFactory.getLogger(WaveformManager.class);
    private static final Gson GSON = new Gson();
    private static final String[] FILES = {
            "burn", "drown", "beat", "compress", "fast_pinch",
            "tide", "heartbeat", "breath", "pinch_intensify",
            "rhythm_step", "grain_friction", "bounce_gradual",
            "wave_ripple", "rain_wash", "variable_speed",
            "signal_light", "tease1", "tease2"
        };
    private static final WaveformManager INSTANCE = new WaveformManager();
    private final Map<String, List<String>> defaults;
    private volatile Map<String, List<String>> waves;

    public static WaveformManager getInstance() { return INSTANCE; }

    private WaveformManager() {
        var loaded = new HashMap<String, List<String>>();
        loaded.put("default", List.of("0A0A0A0A0A0A0A0A", "1414141414141414", "1E1E1E1E1E1E1E1E"));
        for (String name : FILES) {
            try (InputStream stream = getClass().getResourceAsStream("/assets/dglabcraft/waveforms/" + name + ".json")) {
                if (stream != null) load(loaded, name, stream);
            } catch (IOException | RuntimeException invalid) {
                LOG.warn("Cannot load bundled waveform {}", name);
            }
        }
        defaults = waves = Map.copyOf(loaded);
    }

    @Override public void onResourceManagerReload(ResourceManager resources) {
        var next = new HashMap<>(defaults);
        for (var entry : resources.listResources("waveforms", id -> id.getNamespace().equals("dglabcraft")
                && id.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation id = entry.getKey();
            String path = id.getPath();
            String name = path.substring("waveforms/".length(), path.length() - ".json".length());
            try (InputStream stream = entry.getValue().open()) {
                load(next, name, stream);
            } catch (IOException | RuntimeException invalid) {
                LOG.warn("Ignoring invalid waveform {}", id);
            }
        }
        waves = Map.copyOf(next);
    }

    private void load(Map<String, List<String>> next, String name, InputStream stream) throws IOException {
        byte[] bytes = stream.readNBytes(65537);
        if (bytes.length > 65536) throw new IOException("Waveform file too large");
        List<String> frames = parseWaveformJson(new String(bytes, StandardCharsets.UTF_8), GSON);
        if (frames == null || frames.isEmpty() || frames.size() > 1000) throw new IOException("Invalid frame count");
        next.put(name, List.copyOf(frames));
    }

    List<String> parseWaveformJson(String json, Gson gson) {
        String text = json.trim();
        if (!text.startsWith("[") && !text.startsWith("{")) return null;
        JsonElement data = gson.fromJson(text, JsonElement.class);
        if (data.isJsonObject()) data = data.getAsJsonObject().get("data");
        if (data == null || !data.isJsonArray()) return null;
        List<String> frames = new ArrayList<>();
        for (var frame : data.getAsJsonArray()) {
            if (!frame.isJsonPrimitive() || !frame.getAsJsonPrimitive().isString()
                    || !frame.getAsString().matches("[0-9a-fA-F]{16}")) return null;
            frames.add(frame.getAsString());
        }
        return frames;
    }

    public List<String> getWaveform(String id) {
        var current = waves;
        return current.getOrDefault(id, current.get("default"));
    }

    public static String getWaveformIdForDamage(String id) { return DamageTypes.waveform(id); }
}
