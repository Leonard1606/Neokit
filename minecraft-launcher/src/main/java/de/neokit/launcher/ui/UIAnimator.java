package de.neokit.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Lightweight animation utility for the NeoKit UI.
 * All animations run on the EDT via {@link javax.swing.Timer}.
 */
public final class UIAnimator {

    public static final int FRAME_MS = 16;

    private UIAnimator() {}

    public static float easeInOutCubic(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    public static float easeOutCubic(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1f - (float) Math.pow(1f - t, 3);
    }

    /**
     * Runs an eased animation for the given duration, calling {@code onTick} with
     * a value in [0, 1] on every frame. {@code onDone} (optional) fires once on finish.
     */
    public static javax.swing.Timer animate(long durationMs, Consumer<Float> onTick, Runnable onDone) {
        long[] start = {System.currentTimeMillis()};
        javax.swing.Timer timer = new javax.swing.Timer(FRAME_MS, null);
        timer.addActionListener(e -> {
            float t = durationMs <= 0 ? 1f
                    : (float) (System.currentTimeMillis() - start[0]) / durationMs;
            t = Math.min(1f, t);
            onTick.accept(easeInOutCubic(t));
            if (t >= 1f) {
                timer.stop();
                if (onDone != null) onDone.run();
            }
        });
        timer.start();
        return timer;
    }

    @FunctionalInterface
    public interface ColorSetter {
        void set(JComponent comp, Color color);
    }

    /**
     * Smoothly fades a component color from {@code from} to {@code to} with cubic easing.
     */
    public static void fadeColor(JComponent comp, Color from, Color to, long durationMs, ColorSetter setter) {
        if (from.equals(to)) {
            setter.set(comp, to);
            return;
        }
        float[] fromRGB = from.getRGBColorComponents(null);
        float[] toRGB = to.getRGBColorComponents(null);
        animate(durationMs, t -> setter.set(comp, new Color(
                fromRGB[0] + (toRGB[0] - fromRGB[0]) * t,
                fromRGB[1] + (toRGB[1] - fromRGB[1]) * t,
                fromRGB[2] + (toRGB[2] - fromRGB[2]) * t)), () -> setter.set(comp, to));
    }

    /**
     * A repeating "pulse" glow between two colors. Call {@link javax.swing.Timer#stop()}
     * to end the pulse.
     */
    public static javax.swing.Timer pulse(JComponent comp, Color base, Color pulse,
                                          long periodMs, ColorSetter setter) {
        javax.swing.Timer timer = new javax.swing.Timer(FRAME_MS, null);
        long[] start = {System.currentTimeMillis()};
        timer.addActionListener(e -> {
            float cycle = (System.currentTimeMillis() - start[0]) % periodMs / (float) periodMs;
            float t = (float) Math.sin(cycle * Math.PI); // 0 -> 1 -> 0
            setter.set(comp, ThemeManager.mix(base, pulse, t));
        });
        timer.start();
        return timer;
    }
}
