package com.orevision;

import net.minecraft.client.gui.GuiGraphics;

/** Lightweight Apple-inspired liquid-glass surfaces. Uses crisp layered fills, no costly blur pass. */
public final class OreVisionGlass {
    private OreVisionGlass() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int radius, int tint) {
        g.fill(x + 3, y + 5, x + w + 3, y + h + 5, 0x44000000);
        g.fill(x, y, x + w, y + h, tint);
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
        g.fill(x, y, x + w, y + h, hover ? 0xD9444058 : 0xB9272935);
        g.fill(x + 6, y, x + w - 6, y + 1, hover ? 0x88FFFFFF : 0x44FFFFFF);
        g.fill(x, y, x + 2, y + h, hover ? accent : 0x557F83A0);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x18FFFFFF);
    }

    public static void accent(GuiGraphics g, int x, int y, int w) {
        g.fill(x + 8, y, x + w - 8, y + 1, 0x99C8BEFF);
        g.fill(x + 8, y + 1, x + w - 8, y + 2, 0x449B8CFF);
    }
}
