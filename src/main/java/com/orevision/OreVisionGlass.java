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

        int baseAlpha = (color >>> 24) & 255;
        int rgb = color & 0x00FFFFFF;
        // 16x coverage is precomputed once per radius, not recalculated for every frame.
        CornerMask mask = CornerMask.forRadius(r);

        // One central fill plus cached corner scanlines keeps draw calls low.
        if (h > 2 * r) g.fill(x, y + r, x + w, y + h - r, color);
        for (int row = 0; row < r; row++) {
            int inset = mask.inset[row];
            int edgeAlpha = (baseAlpha * mask.coverage[row] + 127) / 255;
            int left = x + inset, right = x + w - inset;
            if (right > left) {
                g.fill(left + (edgeAlpha > 0 ? 1 : 0), y + row, right - (edgeAlpha > 0 ? 1 : 0), y + row + 1, color);
                g.fill(left + (edgeAlpha > 0 ? 1 : 0), y + h - row - 1, right - (edgeAlpha > 0 ? 1 : 0), y + h - row, color);
            }
            if (edgeAlpha > 0 && inset < r) {
                int edgeColor = (edgeAlpha << 24) | rgb;
                g.fill(left, y + row, left + 1, y + row + 1, edgeColor);
                g.fill(right - 1, y + row, right, y + row + 1, edgeColor);
                g.fill(left, y + h - row - 1, left + 1, y + h - row, edgeColor);
                g.fill(right - 1, y + h - row - 1, right, y + h - row, edgeColor);
            }
        }
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int radius, int tint) {
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        // Shadow follows the same rounded silhouette; no square shadow corners.
        rounded(g, x + 3, y + 5, w, h, r, 0x44000000);
        rounded(g, x, y, w, h, r, tint);
        // All reflections are rounded and clipped visually to the panel silhouette.
        rounded(g, x + r, y, Math.max(0, w - 2 * r), 1, 1, 0x55FFFFFF);
        rounded(g, x + 1, y + r, 1, Math.max(0, h - 2 * r), 1, 0x22FFFFFF);
        rounded(g, x + 3, y + 2, Math.max(0, w - 6), 1, 1, 0x18FFFFFF);
        rounded(g, x + 8, y + h - 2, Math.max(0, w - 16), 1, 1, 0x18000000);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h, int tint, boolean highlighted) {
        int r = Math.min(14, h / 2);
        rounded(g, x, y, w, h, r, tint);
        rounded(g, x + 1, y + 1, Math.max(0, w - 2), Math.max(0, h - 2),
            Math.max(0, r - 1), 0x08FFFFFF);
        rounded(g, x + r, y, Math.max(0, w - 2 * r), 1, 1,
            highlighted ? 0x66C8BEFF : 0x33FFFFFF);

    }

    public static void button(GuiGraphics g, int x, int y, int w, int h, boolean hover, int accent) {
        int r = Math.min(14, h / 2);
        rounded(g, x, y, w, h, r, hover ? 0xD9444058 : 0xB9272935);
        rounded(g, x + r, y, Math.max(0, w - 2 * r), 1, 1,
            hover ? 0x88FFFFFF : 0x44FFFFFF);
        rounded(g, x, y + 3, 2, Math.max(0, h - 6), 1,
            hover ? accent : 0x557F83A0);
        rounded(g, x + 2, y + 2, Math.max(0, w - 4), 1, 1, 0x18FFFFFF);
    }

    public static void accent(GuiGraphics g, int x, int y, int w) {
        rounded(g, x + 8, y, Math.max(0, w - 16), 1, 1, 0x99C8BEFF);
        rounded(g, x + 8, y + 1, Math.max(0, w - 16), 1, 1, 0x449B8CFF);
    }
}
