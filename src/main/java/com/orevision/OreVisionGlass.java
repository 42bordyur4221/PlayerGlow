package com.orevision;

import net.minecraft.client.gui.GuiGraphics;

/** Lightweight Apple-inspired liquid-glass surfaces. Uses crisp layered fills, no costly blur pass. */
public final class OreVisionGlass {
    private OreVisionGlass() {}

    /**
     * Rounded rectangle with efficient 16-step edge coverage.
     * Uses scanlines instead of issuing a fill for every corner pixel.
     */
    public static void rounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) { g.fill(x, y, x + w, y + h, color); return; }

        int alpha = (color >>> 24) & 255;
        int rgb = color & 0x00FFFFFF;
        if (alpha == 255) {
            g.fill(x + r, y, x + w - r, y + h, color);
            g.fill(x, y + r, x + w, y + h - r, color);
        } else {
            g.fill(x + r, y, x + w - r, y + h, color);
            g.fill(x, y + r, x + w, y + h - r, color);
        }

        final int quality = 16;
        for (int row = 0; row < r; row++) {
            int covered = 0;
            double insetSum = 0.0;
            for (int sample = 0; sample < quality; sample++) {
                double py = row + (sample + 0.5) / quality;
                double dy = r - py;
                double dx = r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy));
                insetSum += dx;
                covered++;
            }
            int inset = (int)Math.floor(insetSum / covered);
            double fraction = insetSum / covered - inset;
            int edgeAlpha = (int)Math.round(alpha * (1.0 - fraction));
            int yyTop = y + row;
            int yyBottom = y + h - 1 - row;
            if (inset > 0) {
                g.fill(x, yyTop + 1, x + inset, yyTop + 2, (alpha << 24) | rgb);
                g.fill(x + w - inset, yyTop + 1, x + w, yyTop + 2, (alpha << 24) | rgb);
                g.fill(x, yyBottom, x + inset, yyBottom + 1, (alpha << 24) | rgb);
                g.fill(x + w - inset, yyBottom, x + w, yyBottom + 1, (alpha << 24) | rgb);
            }
            if (edgeAlpha > 0 && inset < r) {
                int edge = (edgeAlpha << 24) | rgb;
                g.fill(x + inset, yyTop, x + inset + 1, yyTop + 1, edge);
                g.fill(x + w - inset - 1, yyTop, x + w - inset, yyTop + 1, edge);
                g.fill(x + inset, yyBottom, x + inset + 1, yyBottom + 1, edge);
                g.fill(x + w - inset - 1, yyBottom, x + w - inset, yyBottom + 1, edge);
            }
            if (inset > 0) {
                g.fill(x + inset, yyTop, x + w - inset, yyTop + 1, color);
                g.fill(x + inset, yyBottom, x + w - inset, yyBottom + 1, color);
            }
        }
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int radius, int tint) {
        g.fill(x + 3, y + 5, x + w + 3, y + h + 5, 0x44000000);
        rounded(g, x, y, w, h, radius, tint);
        // Subtle inner rim and top glass reflection.
        g.fill(x + radius, y, x + w - radius, y + 1, 0x55FFFFFF);
        g.fill(x + 1, y + radius, x + 2, y + h - radius, 0x22FFFFFF);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x18FFFFFF);
        g.fill(x + 8, y + h - 2, x + w - 8, y + h - 1, 0x18000000);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h, int tint, boolean highlighted) {
        g.fill(x, y, x + w, y + h, tint);
        g.fill(x + 8, y, x + w - 8, y + 1, highlighted ? 0x66C8BEFF : 0x33FFFFFF);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x18FFFFFF);
        if (highlighted) g.fill(x, y, x + 2, y + h, 0xAA9B8CFF);
    }

    public static void button(GuiGraphics g, int x, int y, int w, int h, boolean hover, int accent) {
        rounded(g, x, y, w, h, Math.min(12, h / 2), hover ? 0xD9444058 : 0xB9272935);
        g.fill(x + 6, y, x + w - 6, y + 1, hover ? 0x88FFFFFF : 0x44FFFFFF);
        g.fill(x, y, x + 2, y + h, hover ? accent : 0x557F83A0);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x18FFFFFF);
    }

    public static void accent(GuiGraphics g, int x, int y, int w) {
        g.fill(x + 8, y, x + w - 8, y + 1, 0x99C8BEFF);
        g.fill(x + 8, y + 1, x + w - 8, y + 2, 0x449B8CFF);
    }
}
