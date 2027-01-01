package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

import java.lang.reflect.Field;

/**
 * Client-side fullbright. Vanilla's gamma slider is capped at 1.0, which is
 * not enough for dark caves. Set the underlying option value directly to a
 * high gamma while enabled, then restore the exact previous value.
 */
public final class OreVisionFullBright {
    private static final double FULL_BRIGHT_GAMMA = 16.0;
    private static Field gammaValueField;
    private static boolean reflectionResolved;
    private static boolean captured;
    private static double previousGamma;

    private OreVisionFullBright() {}

    public static void tick(Minecraft mc) {
        if (mc == null || mc.options == null) return;
        OptionInstance<Double> gamma = mc.options.gamma();

        if (OreVisionConfig.fullBrightEnabled) {
            if (!captured) {
                previousGamma = gamma.get();
                captured = true;
            }
            setGamma(gamma, FULL_BRIGHT_GAMMA);
        } else if (captured) {
            setGamma(gamma, previousGamma);
            captured = false;
        }
    }

    @SuppressWarnings("unchecked")
    private static void setGamma(OptionInstance<Double> gamma, double value) {
        try {
            if (!reflectionResolved) {
                gammaValueField = OptionInstance.class.getDeclaredField("value");
                gammaValueField.setAccessible(true);
                reflectionResolved = true;
            }
            gammaValueField.set(gamma, value);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            // Safe fallback: vanilla maximum brightness, even if deep-cave
            // illumination cannot be forced on this particular runtime.
            gamma.set(Math.min(1.0, value));
            if (OreVisionConfig.fullBrightEnabled) {
                System.err.println("[PROVision] FullBright could not apply extended gamma: " + exception.getMessage());
            }
        }
    }
}
