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
    private boolean draggingRange;
    private int selectedColorIndex = -1;
    private int paletteX, paletteY;

    public OreVisionOresScreen(Screen parent) {
        super(Component.literal("OreVision — настройки руд"));
        this.parent = parent;
    }
    @Override protected void init() { clearWidgets(); }
    private int px() { return Math.max(8, width / 2 - 250); }
    private int py() { return Math.max(8, height / 2 - 170); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void control(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, boolean active, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT));
        g.fill(x, y, x + 3, y + h, accent);
        g.drawString(font, Component.literal(label), x + 10, y + (h - 8) / 2, WHITE, false);
    }
    private void drawRangeSlider(GuiGraphics g, int x, int y, int w, int value, int min, int max) {
        g.drawString(font, Component.literal("Дальность руд: " + value + " блоков"), x + 10, y + 2, WHITE, false);
        int start = x + 12, end = x + w - 14, trackY = y + 23;
        g.fill(start, trackY - 2, end, trackY + 2, LINE);
        int knob = start + (int)Math.round((value - min) * (end - start) / (double)(max - min));
        g.fill(start, trackY - 1, knob, trackY + 2, ACCENT);
        g.fill(knob - 5, trackY - 5, knob + 5, trackY + 5, 0xFF0A1722);
        g.fill(knob - 3, trackY - 4, knob + 4, trackY + 4, ACCENT);
        g.fill(knob - 2, trackY - 3, knob + 3, trackY + 3, 0xFFEAFBFF);
    }
    private void setRangeFromMouse(double mouseX) {
        int start = px() + 18 + 12, end = px() + 18 + 464 - 14;
        double ratio = Math.max(0.0, Math.min(1.0, (mouseX - start) / (double)(end - start)));
        OreVisionConfig.oreRange = 16 + (int)Math.round(ratio * 32);
        OreVisionConfig.save();
    }
    private void oreRow(GuiGraphics g, int index, int x, int y, int mx, int my) {
        boolean enabled = OreVisionConfig.oreEnabled[index];
        control(g, x, y, 188, 27, (enabled ? "✓  " : "×  ") + OreVisionConfig.ORE_NAMES[index],
            mx, my, enabled, enabled ? ACCENT : LINE);
        int color = OreVisionConfig.oreColors[index] & 0xFFFFFF;
        g.fill(x + 195, y, x + 229, y + 27, PANEL_LIGHT);
        g.fill(x + 204, y + 6, x + 220, y + 21, 0xFF000000 | color);
        g.fill(x + 195, y, x + 198, y + 27, selectedColorIndex == index ? ACCENT : LINE);
    }
    private int nextColor(int color) {
        for (int i = 0; i < COLOR_OPTIONS.length; i++)
            if (COLOR_OPTIONS[i] == color) return COLOR_OPTIONS[(i + 1) % COLOR_OPTIONS.length];
        return COLOR_OPTIONS[0];
    }
    private void drawColorPalette(GuiGraphics g, int mx, int my) {
        if (selectedColorIndex < 0) return;
        int paletteW = 112, paletteH = 60;
        g.fill(paletteX - 3, paletteY - 3, paletteX + paletteW + 3, paletteY + paletteH + 3, 0xF508111D);
        g.fill(paletteX - 3, paletteY - 3, paletteX + paletteW + 3, paletteY, ACCENT);
        g.fill(paletteX - 3, paletteY + paletteH, paletteX + paletteW + 3, paletteY + paletteH + 3, LINE);
        for (int i = 0; i < COLOR_OPTIONS.length; i++) {
            int cx = paletteX + 5 + (i % 4) * 27;
            int cy = paletteY + 5 + (i / 4) * 27;
            int color = 0xFF000000 | COLOR_OPTIONS[i];
            g.fill(cx - 2, cy - 2, cx + 20, cy + 20, i == selectedColorIndex ? ACCENT : LINE);
            g.fill(cx, cy, cx + 16, cy + 16, color);
            if (OreVisionConfig.oreColors[selectedColorIndex] == COLOR_OPTIONS[i])
                g.fill(cx + 5, cy + 5, cx + 11, cy + 11, 0xFFFFFFFF);
        }
    }
    private void openColorPalette(int index, int rowX, int rowY) {
        selectedColorIndex = index;
        paletteX = Math.max(px() + 12, Math.min(rowX + 190, px() + 500 - 124));
        paletteY = Math.max(py() + 58, Math.min(rowY + 30, py() + 340 - 76));
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = px(), y = py();
        g.fill(x + 4, y + 5, x + 504, y + 345, 0x55000000);
        g.fill(x, y, x + 500, y + 340, PANEL);
        g.fill(x, y, x + 500, y + 3, ACCENT);
        g.drawString(font, Component.literal("OreVision  /  РУДЫ"), x + 18, y + 14, WHITE, false);
        g.drawString(font, Component.literal("ВЫБЕРИ РУДЫ, ДАЛЬНОСТЬ И ЦВЕТ КОНТУРА"), x + 18, y + 32, MUTED, false);
        g.fill(x + 16, y + 50, x + 484, y + 51, LINE);
        drawRangeSlider(g, x + 18, y + 57, 464, OreVisionConfig.oreRange, 16, 48);
        int left = x + 18, right = x + 258, startY = y + 111;
        for (int i = 0; i < OreVisionConfig.ORE_NAMES.length; i++) {
            int col = i / 5;
            int row = i % 5;
            oreRow(g, i, col == 0 ? left : right, startY + row * 31, mx, my);
        }
        control(g, x + 382, y + 302, 100, 24, "← Назад", mx, my, false, ACCENT);
        drawColorPalette(g, mx, my);
    }
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = px(), y = py();
        if (selectedColorIndex >= 0) {
            if (inside(mx, my, paletteX, paletteY, 112, 60)) {
                int col = (int)((mx - paletteX - 5) / 27);
                int row = (int)((my - paletteY - 5) / 27);
                if (col >= 0 && col < 4 && row >= 0 && row < 2) {
                    int option = row * 4 + col;
                    if (option < COLOR_OPTIONS.length) {
                        OreVisionConfig.oreColors[selectedColorIndex] = COLOR_OPTIONS[option];
                        OreVisionConfig.save();
                    }
                }
                selectedColorIndex = -1;
                return true;
            }
            selectedColorIndex = -1;
            return true;
        }
        if (inside(mx, my, x + 382, y + 302, 100, 24)) { if (minecraft != null) minecraft.setScreen(parent); return true; }
        if (inside(mx, my, x + 18, y + 57, 464, 34)) {
            draggingRange = true;
            setRangeFromMouse(mx);
            return true;
        }
        int left = x + 18, right = x + 258, startY = y + 111;
        for (int i = 0; i < OreVisionConfig.ORE_NAMES.length; i++) {
            int col = i / 5, row = i % 5;
            int rowX = col == 0 ? left : right, rowY = startY + row * 31;
            if (inside(mx, my, rowX, rowY, 188, 27)) {
                OreVisionConfig.oreEnabled[i] = !OreVisionConfig.oreEnabled[i];
                OreVisionConfig.save();
                return true;
            }
            if (inside(mx, my, rowX + 195, rowY, 34, 27)) {
                openColorPalette(i, rowX, rowY);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override
    public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        if (draggingRange && button == 0) {
            setRangeFromMouse(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dragX, dragY);
    }
    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && draggingRange) {
            draggingRange = false;
            OreVisionConfig.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
