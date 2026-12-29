package com.orevision;

import net.minecraft.client.gui.GuiGraphics;

/** Lightweight Apple-inspired liquid-glass surfaces. Uses crisp layered fills, no costly blur pass. */
public final class OreVisionGlass {
    private OreVisionGlass() {}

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
        final int samples = 16;

        for (int row = 0; row < h; row++) {
            int cornerRow = Math.min(row, h - 1 - row);
            if (cornerRow >= r) {
                g.fill(x, y + row, x + w, y + row + 1, color);
                continue;
            }

            double insetSum = 0.0;
            for (int sample = 0; sample < samples; sample++) {
                double py = cornerRow + (sample + 0.5) / samples;
                double dy = r - py;
                insetSum += r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy));
            }
            double insetAverage = insetSum / samples;
            int inset = (int) Math.floor(insetAverage);
            double edgeCoverage = 1.0 - (insetAverage - inset);
            int edgeAlpha = (int) Math.round(baseAlpha * edgeCoverage);

            // Antialiased outermost pixels, followed by one non-overlapping solid span.
            if (edgeAlpha > 0 && inset < r) {
                int edgeColor = (edgeAlpha << 24) | rgb;
                g.fill(x + inset, y + row, x + inset + 1, y + row + 1, edgeColor);
                g.fill(x + w - inset - 1, y + row, x + w - inset, y + row + 1, edgeColor);
            }
            int innerLeft = x + inset + 1;
            int innerRight = x + w - inset - 1;
            if (innerRight > innerLeft) {
                g.fill(innerLeft, y + row, innerRight, y + row + 1, color);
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
        if (highlighted) rounded(g, x, y + 3, 2, Math.max(0, h - 6), 1, 0xAA9B8CFF);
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
