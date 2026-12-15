package com.lumoren.dglabcraft.feedback;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import static com.lumoren.dglabcraft.feedback.FeedbackEngine.*;

/** V3 wire order. Materialize and validate the complete batch before sending its first frame. */
public final class Commands {
    private Commands() {}

    public static List<String> encode(Plan plan, Function<String, List<String>> waveforms) {
        List<String> frames = new ArrayList<>();
        if (plan.a == Action.STOP) frames.add("strength-1+2+0");
        if (plan.b == Action.STOP) frames.add("strength-2+2+0");
        if (clear(plan.a)) frames.add("clear-1");
        if (clear(plan.b)) frames.add("clear-2");
        if (play(plan.a)) pulses(frames, "A", waveforms.apply(plan.next.a.wave));
        if (play(plan.b)) pulses(frames, "B", waveforms.apply(plan.next.b.wave));
        if (play(plan.a) || plan.a == Action.ADJUST) frames.add("strength-1+2+" + plan.next.a.intensity);
        if (play(plan.b) || plan.b == Action.ADJUST) frames.add("strength-2+2+" + plan.next.b.intensity);
        return Collections.unmodifiableList(frames);
    }

    private static boolean clear(Action action) { return action == Action.REPLACE || action == Action.STOP; }
    private static boolean play(Action action) { return action == Action.REPLACE || action == Action.REFRESH; }

    private static void pulses(List<String> frames, String channel, List<String> data) {
        if (data == null || data.isEmpty()) throw new IllegalArgumentException("Empty waveform");
        for (int start = 0; start < data.size(); start += 100) {
            StringBuilder pulse = new StringBuilder("pulse-").append(channel).append(":[");
            for (int i = start; i < Math.min(start + 100, data.size()); i++) {
                String hex = data.get(i);
                if (hex == null || !hex.matches("[a-fA-F0-9]{16}")) throw new IllegalArgumentException("Invalid pulse");
                if (i != start) pulse.append(',');
                pulse.append('"').append(hex.toUpperCase(Locale.ROOT)).append('"');
            }
            frames.add(pulse.append(']').toString());
        }
    }
}
