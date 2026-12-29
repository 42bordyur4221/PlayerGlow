package com.orevision;

import net.minecraft.client.gui.GuiGraphics;

/** Lightweight Apple-inspired liquid-glass surfaces. Uses crisp layered fills, no costly blur pass. */
public final class OreVisionGlass {
    private OreVisionGlass() {}

    public static void rounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x + r, y, x + w - r, y + h, color);
        g.fill(x, y + r, x + w, y + h - r, color);
        int alpha = color >>> 24;
        int rgb = color & 0x00FFFFFF;
        final int samples = 8;
        for (int cy = 0; cy < 2; cy++) for (int cx = 0; cx < 2; cx++) {
            int ox = cx == 0 ? x : x + w - r;
            int oy = cy == 0 ? y : y + h - r;
            double centerX = cx == 0 ? r : 0;
            double centerY = cy == 0 ? r : 0;
            for (int py = 0; py < r; py++) for (int px = 0; px < r; px++) {
                int covered = 0;
                for (int sy = 0; sy < samples; sy++) for (int sx = 0; sx < samples; sx++) {
                    double dx = px + (sx + 0.5) / samples - centerX;
                    double dy = py + (sy + 0.5) / samples - centerY;
                    if (dx * dx + dy * dy <= (double) r * r) covered++;
                }
                if (covered == 0) continue;
                int a = (alpha * covered + samples * samples / 2) / (samples * samples);
                g.fill(ox + px, oy + py, ox + px + 1, oy + py + 1, (a << 24) | rgb);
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
