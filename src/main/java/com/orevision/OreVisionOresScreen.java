package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionOresScreen extends Screen {
    private final Screen parent;
    private static final int[] RANGE_OPTIONS = {16, 24, 32, 40, 48};
    private static final int[] COLOR_OPTIONS = {0x26F2FF, 0x33FF40, 0xFFD21A, 0xFF7326, 0xFF2929, 0x3359FF, 0xFFFFFF, 0xD66BFF};
    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int LINE = 0xFF304258;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int WHITE = 0xFFF3F7FC;
    private static final int MUTED = 0xFF91A5BC;

    public OreVisionOresScreen(Screen parent) {
        super(Component.literal("OreVision — настройки руд"));
        this.parent = parent;
    }
    @Override protected void init() { clearWidgets(); }
    private int px() { return Math.max(8, width / 2 - 250); }
    private int py() { return Math.max(8, height / 2 - 160); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void control(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, boolean active, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT));
        g.fill(x, y, x + 3, y + h, accent);
        g.drawString(font, Component.literal(label), x + 10, y + (h - 8) / 2, WHITE, false);
    }
    private void oreRow(GuiGraphics g, int index, int x, int y, int mx, int my) {
        boolean enabled = OreVisionConfig.oreEnabled[index];
        control(g, x, y, 188, 27, (enabled ? "✓  " : "×  ") + OreVisionConfig.ORE_NAMES[index],
            mx, my, enabled, enabled ? ACCENT : LINE);
        int color = OreVisionConfig.oreColors[index] & 0xFFFFFF;
        g.fill(x + 195, y, x + 229, y + 27, PANEL_LIGHT);
        g.fill(x + 204, y + 6, x + 220, y + 21, 0xFF000000 | color);
        g.drawString(font, Component.literal("Цвет"), x + 234, y + 9, MUTED, false);
    }
    private int nextColor(int color) {
        for (int i = 0; i < COLOR_OPTIONS.length; i++)
            if (COLOR_OPTIONS[i] == color) return COLOR_OPTIONS[(i + 1) % COLOR_OPTIONS.length];
        return COLOR_OPTIONS[0];
    }
    private int nextRange() {
        for (int i = 0; i < RANGE_OPTIONS.length; i++)
            if (RANGE_OPTIONS[i] == OreVisionConfig.oreRange) return RANGE_OPTIONS[(i + 1) % RANGE_OPTIONS.length];
        return RANGE_OPTIONS[0];
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = px(), y = py();
        g.fill(x + 4, y + 5, x + 504, y + 325, 0x55000000);
        g.fill(x, y, x + 500, y + 320, PANEL);
        g.fill(x, y, x + 500, y + 3, ACCENT);
        g.drawString(font, Component.literal("OreVision  /  РУДЫ"), x + 18, y + 14, WHITE, false);
        g.drawString(font, Component.literal("ВЫБЕРИ РУДЫ, ДАЛЬНОСТЬ И ЦВЕТ КОНТУРА"), x + 18, y + 32, MUTED, false);
        g.fill(x + 16, y + 50, x + 484, y + 51, LINE);
        control(g, x + 18, y + 61, 464, 28, "Дальность отображения: " + OreVisionConfig.oreRange + " блоков  ·  нажми, чтобы изменить",
            mx, my, false, ACCENT);
        int left = x + 18, right = x + 258, startY = y + 101;
        for (int i = 0; i < OreVisionConfig.ORE_NAMES.length; i++) {
            int col = i / 5;
            int row = i % 5;
            oreRow(g, i, col == 0 ? left : right, startY + row * 31, mx, my);
        }
        control(g, x + 382, y + 286, 100, 24, "← Назад", mx, my, false, ACCENT);
    }
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = px(), y = py();
        if (inside(mx, my, x + 382, y + 286, 100, 24)) { if (minecraft != null) minecraft.setScreen(parent); return true; }
        if (inside(mx, my, x + 18, y + 61, 464, 28)) {
            OreVisionConfig.oreRange = nextRange();
            OreVisionConfig.save();
            return true;
        }
        int left = x + 18, right = x + 258, startY = y + 101;
        for (int i = 0; i < OreVisionConfig.ORE_NAMES.length; i++) {
            int col = i / 5, row = i % 5;
            int rowX = col == 0 ? left : right, rowY = startY + row * 31;
            if (inside(mx, my, rowX, rowY, 188, 27)) {
                OreVisionConfig.oreEnabled[i] = !OreVisionConfig.oreEnabled[i];
                OreVisionConfig.save();
                return true;
            }
            if (inside(mx, my, rowX + 195, rowY, 34, 27)) {
                OreVisionConfig.oreColors[i] = nextColor(OreVisionConfig.oreColors[i]);
                OreVisionConfig.save();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
