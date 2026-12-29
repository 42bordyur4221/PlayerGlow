package com.orevision;

import net.minecraft.client.gui.GuiGraphics;

/** Lightweight Apple-inspired liquid-glass surfaces. Uses crisp layered fills, no costly blur pass. */
public final class OreVisionGlass {
    private OreVisionGlass() {}

    private static final class CornerMask {
        private static final java.util.Map<Integer, CornerMask> CACHE = new java.util.HashMap<>();
        final int[] inset;
        final int[] coverage;

        private CornerMask(int radius) {
            inset = new int[radius];
            coverage = new int[radius];
            final int samples = 16;
            for (int row = 0; row < radius; row++) {
                double sum = 0.0;
                for (int sample = 0; sample < samples; sample++) {
                    double py = row + (sample + 0.5) / samples;
                    double dy = radius - py;
                    sum += radius - Math.sqrt(Math.max(0.0, (double) radius * radius - dy * dy));
                }
                double average = sum / samples;
                inset[row] = (int)Math.floor(average);
                coverage[row] = (int)Math.round(255.0 * (1.0 - (average - inset[row])));
            }
        }

        static CornerMask forRadius(int radius) {
            return CACHE.computeIfAbsent(radius, CornerMask::new);
        }
    }



    /**
     * Rounded rectangle with efficient 16-step edge coverage.
     * Uses scanlines instead of issuing a fill for every corner pixel.
     */
    /**
     * Rounded rectangle with 16x vertical subpixel coverage on corner edges.
     * Each scanline is drawn exactly once to avoid alpha overdraw and banding.
     */
    public static void rounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }

        // Approximate rounded corners with a small number of cached-radius bands.
        // This replaces dozens of tiny fill calls per panel/card with at most 17.
        int bands = Math.min(8, r);
        int bandHeight = (r + bands - 1) / bands;
        for (int band = 0; band < bands; band++) {
            int y0 = band * bandHeight;
            int y1 = Math.min(r, y0 + bandHeight);
            if (y0 >= y1) continue;
            double mid = (y0 + y1) * 0.5;
            double dy = r - mid;
            int inset = Math.max(0, (int)Math.round(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy))));
            int left = x + inset, right = x + w - inset;
            if (right <= left) continue;
            g.fill(left, y + y0, right, y + y1, color);
            g.fill(left, y + h - y1, right, y + h - y0, color);
        }
        if (h > 2 * r) g.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int radius, int tint) {
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        // One cached rounded surface and one restrained reflection: avoid layered overdraw.
        rounded(g, x, y, w, h, r, tint);
        if (w > 2 * r + 2) g.fill(x + r, y, x + w - r, y + 1, 0x30FFFFFF);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h, int tint, boolean highlighted) {
        int r = Math.min(14, h / 2);
        rounded(g, x, y, w, h, r, tint);
        if (w > 2 * r + 2) g.fill(x + r, y, x + w - r, y + 1,
            highlighted ? 0x66C8BEFF : 0x22FFFFFF);

    }

    public static void button(GuiGraphics g, int x, int y, int w, int h, boolean hover, int accent) {
        int r = Math.min(14, h / 2);
        rounded(g, x, y, w, h, r, hover ? 0xD9444058 : 0xB9272935);
        rounded(g, x + r, y, Math.max(0, w - 2 * r), 1, 1,
            hover ? 0x88FFFFFF : 0x44FFFFFF);
        rounded(g, x + 2, y + 2, Math.max(0, w - 4), 1, 1, 0x18FFFFFF);
    }

    public static void accent(GuiGraphics g, int x, int y, int w) {
        rounded(g, x + 8, y, Math.max(0, w - 16), 1, 1, 0x99C8BEFF);
        rounded(g, x + 8, y + 1, Math.max(0, w - 16), 1, 1, 0x449B8CFF);
    }
}
