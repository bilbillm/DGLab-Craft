package com.lumoren.dglabcraft.util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.lumoren.dglabcraft.feedback.DamageTypes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Built-in defaults plus one immutable replacement map per resource reload. */
public final class WaveformManager {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger(WaveformManager.class.getName());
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
        Map<String, List<String>> loaded = new HashMap<String, List<String>>();
        loaded.put("default", java.util.Arrays.asList("0A0A0A0A0A0A0A0A", "1414141414141414", "1E1E1E1E1E1E1E1E"));
        for (String name : FILES) {
            try (InputStream stream = getClass().getResourceAsStream("/assets/dglabcraft/waveforms/" + name + ".json")) {
                if (stream != null) load(loaded, name, stream);
            } catch (IOException | RuntimeException invalid) {
                LOG.warning("Cannot load bundled waveform " + name);
            }
        }
        defaults = waves = java.util.Collections.unmodifiableMap(loaded);
    }



    private void load(Map<String, List<String>> next, String name, InputStream stream) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        for (int count; (count = stream.read(buffer)) != -1;) {
            if (out.size() + count > 65536) throw new IOException("Waveform file too large");
            out.write(buffer, 0, count);
        }
        byte[] bytes = out.toByteArray();
        if (bytes.length > 65536) throw new IOException("Waveform file too large");
        List<String> frames = parseWaveformJson(new String(bytes, StandardCharsets.UTF_8), GSON);
        if (frames == null || frames.isEmpty() || frames.size() > 1000) throw new IOException("Invalid frame count");
        next.put(name, java.util.Collections.unmodifiableList(frames));
    }

    List<String> parseWaveformJson(String json, Gson gson) {
        String text = json.trim();
        if (!text.startsWith("[") && !text.startsWith("{")) return null;
        JsonElement data = gson.fromJson(text, JsonElement.class);
        if (data.isJsonObject()) data = data.getAsJsonObject().get("data");
        if (data == null || !data.isJsonArray()) return null;
        List<String> frames = new ArrayList<>();
        for (JsonElement frame : data.getAsJsonArray()) {
            if (!frame.isJsonPrimitive() || !frame.getAsJsonPrimitive().isString()
                    || !frame.getAsString().matches("[0-9a-fA-F]{16}")) return null;
            frames.add(frame.getAsString());
        }
        return frames;
    }

    public List<String> getWaveform(String id) {
        Map<String, List<String>> current = waves;
        return current.getOrDefault(id, current.get("default"));
    }

    public static String getWaveformIdForDamage(String id) { return DamageTypes.waveform(id); }
}
