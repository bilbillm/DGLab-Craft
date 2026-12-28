package com.lumoren.dglabcraft.feedback;

/** Immutable App report. Missing limits never grant permission to output. */
public final class Limits {
    public static final Limits UNKNOWN = new Limits(0, 0);
    public final int a, b;

    private Limits(int a, int b) {
        this.a = a;
        this.b = b;
    }

    public static int effective(int limit, double percent) {
        if (!Double.isFinite(percent) || percent <= 0 || limit < 0 || limit > 200) return 0;
        return limit * Math.min(100, (int) percent) / 100;
    }

    /** Invalid frames do not partially replace a valid pair. Preserve legacy single-channel reports. */
    public Limits report(String message) {
        if (message == null || message.length() > 32 || !message.startsWith("strength-")) return this;
        String[] parts = message.substring(9).split("\\+", -1);
        if (parts.length != 3 && parts.length != 4) return this;
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].matches("[0-9]{1,3}")) return this;
            values[i] = Integer.parseInt(parts[i]);
            if (values[i] > 200) return this;
        }
        int nextA = a, nextB = b;
        if (parts.length == 4) {
            nextA = values[2];
            nextB = values[3];
        } else if (values[1] <= 2) {
            if (values[0] == 1) nextA = values[2];
            if (values[0] == 2) nextB = values[2];
        }
        return a == nextA && b == nextB ? this : new Limits(nextA, nextB);
    }
}
