package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the render thread spends its time, for client scenarios (wiki Development, "Frame profile"): {@code start} looks at its stack every few
 * milliseconds on a thread of its own, {@code top} names the methods by share. Nothing runs, and nothing is counted, unless a scenario starts it.
 */
public final class FrameProfile {
    private static final List<StackTraceElement[]> STACKS = new ArrayList<>();
    private static volatile Thread sampler;

    private FrameProfile() {}

    /** Samples {@code target} for {@code millis}, forgetting what was sampled before. */
    public static synchronized String start(Thread target, int millis, int every) {
        Thread before = sampler;
        if (before != null) before.interrupt();
        synchronized (STACKS) {
            STACKS.clear();
        }
        Thread t = new Thread(() -> {
            long end = System.nanoTime() + millis * 1_000_000L;
            try {
                while (System.nanoTime() < end) {
                    StackTraceElement[] stack = target.getStackTrace();
                    synchronized (STACKS) {
                        if (sampler != Thread.currentThread()) return;
                        STACKS.add(stack);
                    }
                    Thread.sleep(every);
                }
            } catch (InterruptedException e) {
                // another run began
            }
        }, "LegacyConnector frame profile");
        t.setDaemon(true);
        sampler = t;
        t.start();
        return "profiling";
    }

    /** The {@code count} methods most often on the stack ({@code self}: at its top, the JDK and LWJGL counted for their caller) whose class name matches {@code only}. */
    public static String top(boolean self, String only, int count) {
        synchronized (STACKS) {
            return top(STACKS, self, only, count);
        }
    }

    static String top(List<StackTraceElement[]> stacks, boolean self, String only, int count) {
        var wanted = java.util.regex.Pattern.compile(only);
        Map<String, Integer> hits = new HashMap<>();
        for (StackTraceElement[] stack : stacks) {
            Set<String> seen = new HashSet<>(); // a method that calls itself counts once
            for (StackTraceElement e : stack) {
                String cls = e.getClassName();
                if (self && (cls.startsWith("java.") || cls.startsWith("jdk.") || cls.startsWith("sun.") || cls.startsWith("org.lwjgl."))) continue;
                if (wanted.matcher(cls).find() && seen.add(cls.substring(cls.lastIndexOf('.') + 1) + "." + e.getMethodName()))
                    hits.merge(cls.substring(cls.lastIndexOf('.') + 1) + "." + e.getMethodName(), 1, Integer::sum);
                if (self) break;
            }
        }
        StringBuilder out = new StringBuilder(stacks.size() + " samples:");
        String[] names = hits.keySet().toArray(String[]::new);
        Arrays.sort(names, (a, b) -> hits.get(b).equals(hits.get(a)) ? a.compareTo(b) : hits.get(b) - hits.get(a));
        for (int i = 0; i < names.length && i < count; i++)
            out.append(' ').append(names[i]).append('=').append(String.format(java.util.Locale.ROOT, "%.1f%%", 100.0 * hits.get(names[i]) / stacks.size()));
        return out.toString();
    }
}
