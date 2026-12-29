package com.orevision;

import net.minecraft.client.Minecraft;

/** Client-side maximum-brightness toggle. Restores the user's gamma when disabled. */
public final class OreVisionFullBright {
    private static boolean captured;
    private static double previousGamma;

    private OreVisionFullBright() {}

    public static void tick(Minecraft mc) {
        if (mc == null || mc.options == null) return;
        if (OreVisionConfig.fullBrightEnabled) {
            if (!captured) {
                previousGamma = mc.options.gamma().get();
                captured = true;
            }
            // Gamma's vanilla slider tops out at 1.0; setting it every tick also
            // prevents another client-side option update from silently disabling it.
            mc.options.gamma().set(1.0);
        } else if (captured) {
            mc.options.gamma().set(previousGamma);
            captured = false;
        }
    }
}
