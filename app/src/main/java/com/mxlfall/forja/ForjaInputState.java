package com.mxlfall.forja;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Engine-independent digital input ownership. All calls belong on the UI thread.
 * Each physical key, axis direction or touch pointer owns its own source id.
 * Multiple sources can hold the same engine key without prematurely releasing it.
 */
public final class ForjaInputState {
    public interface Sink { void key(int code, boolean down); }
    private final Sink sink;
    private final Map<String, Set<Integer>> bySource = new HashMap<>();
    private final Map<Integer, Integer> counts = new HashMap<>();

    public ForjaInputState(Sink sink) {
        if (sink == null) throw new IllegalArgumentException("sink");
        this.sink = sink;
    }

    public void replace(String source, int... keys) {
        if (source == null || source.isEmpty()) throw new IllegalArgumentException("source");
        Set<Integer> next = new HashSet<>();
        for (int key : keys) {
            if (key < 0) throw new IllegalArgumentException("key");
            next.add(key);
        }
        Set<Integer> old = bySource.get(source);
        if (old == null) old = java.util.Collections.emptySet();
        // Update ownership first, so each transition is emitted only once.
        Set<Integer> ups = new java.util.TreeSet<>();
        Set<Integer> downs = new java.util.TreeSet<>();
        for (int key : old) {
            if (next.contains(key)) continue;
            int n = counts.get(key) - 1;
            if (n == 0) { counts.remove(key); ups.add(key); }
            else counts.put(key, n);
        }
        for (int key : next) {
            if (old.contains(key)) continue;
            Integer count = counts.get(key);
            int n = count == null ? 0 : count;
            counts.put(key, n + 1);
            if (n == 0) downs.add(key);
        }
        if (next.isEmpty()) bySource.remove(source);
        else bySource.put(source, next);
        for (int key : ups) sink.key(key, false);
        for (int key : downs) sink.key(key, true);
    }

    public void release(String source) { replace(source); }

    /** Prefix must include its delimiter, e.g. "device:12:". */
    public void releasePrefix(String prefix) {
        if (prefix == null || prefix.isEmpty()) throw new IllegalArgumentException("prefix");
        for (String source : new HashSet<>(bySource.keySet()))
            if (source.startsWith(prefix)) release(source);
    }

    public void releaseAll() {
        Set<Integer> keys = new java.util.TreeSet<>(counts.keySet());
        bySource.clear();
        counts.clear();
        for (int key : keys) sink.key(key, false);
    }

    public boolean isPressed(int key) { return counts.containsKey(key); }

    /** Radial deadzone with rescaling and unit-circle clamping. */
    public static float[] stick(float x, float y, float deadzone) {
        if (Float.isNaN(x) || Float.isInfinite(x) || Float.isNaN(y) || Float.isInfinite(y) ||
            Float.isNaN(deadzone) || Float.isInfinite(deadzone) || deadzone < 0f || deadzone >= 1f)
            return new float[]{0f, 0f};
        double length = Math.hypot(x, y);
        if (length <= deadzone) return new float[]{0f, 0f};
        double magnitude = (Math.min(1d, length) - deadzone) / (1d - deadzone);
        return new float[]{(float)(x / length * magnitude), (float)(y / length * magnitude)};
    }
}
