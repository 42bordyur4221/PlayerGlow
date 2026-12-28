package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionEspScreen extends Screen {
    private final Screen parent;
    private static final int[] RANGE_OPTIONS = {16, 32, 48, 64, 80, 96};
    private static final int[] COLOR_OPTIONS = {
        0xFF4040, 0xFF9A32, 0xFFD83D, 0x45E879,
        0x35D9FF, 0x5577FF, 0xB060FF, 0xFFFFFF
    };
    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int LINE = 0xFF304258;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int WHITE = 0xFFF3F7FC;
    private static final int MUTED = 0xFF91A5BC;
    private boolean draggingRange;

    public OreVisionEspScreen(Screen parent) {
        super(Component.literal("OreVision — ESP"));
        this.parent = parent;
    }

    @Override
    protected void init() { clearWidgets(); }

    private int px() { return Math.max(8, width / 2 - 250); }
    private int py() { return Math.max(8, height / 2 - 170); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void control(GuiGraphics g, int x, int y, int w, int h, String label,
                         int mx, int my, boolean active, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT));
        g.fill(x, y, x + 3, y + h, accent);
        g.drawString(font, Component.literal(label), x + 10, y + (h - 8) / 2, WHITE, false);
    }
    private void toggle(GuiGraphics g, int x, int y, int w, String label, boolean enabled, int mx, int my) {
        control(g, x, y, w, 27, label, mx, my, enabled, enabled ? ACCENT : LINE);
        int sx = x + w - 49;
        g.fill(sx, y + 6, sx + 38, y + 21, enabled ? 0xFF176B83 : 0xFF394657);
        g.fill(enabled ? sx + 25 : sx + 2, y + 8, enabled ? sx + 36 : sx + 13, y + 19,
            enabled ? 0xFF7CE8FF : 0xFF9AA9B9);
    }
    private void drawRangeSlider(GuiGraphics g, int x, int y, int w, int value, int min, int max) {
        g.drawString(font, Component.literal("Дальность ESP: " + value + " блоков"), x + 10, y + 2, WHITE, false);
        int start = x + 12, end = x + w - 14, trackY = y + 23;
        g.fill(start, trackY - 2, end, trackY + 2, LINE);
        int knob = start + (int)Math.round((value - min) * (end - start) / (double)(max - min));
        g.fill(start, trackY - 1, knob, trackY + 2, ACCENT);
        g.fill(knob - 5, trackY - 5, knob + 5, trackY + 5, 0xFF0A1722);
        g.fill(knob - 3, trackY - 4, knob + 4, trackY + 4, ACCENT);
        g.fill(knob - 2, trackY - 3, knob + 3, trackY + 3, 0xFFEAFBFF);
    }
    private void setRangeFromMouse(double mouseX) {
        int start = px() + 18 + 12, end = px() + 18 + 220 - 14;
        double ratio = Math.max(0.0, Math.min(1.0, (mouseX - start) / (double)(end - start)));
        OreVisionConfig.espRange = 16 + (int)Math.round(ratio * 80);
        OreVisionConfig.save();
    }
    private void colorControl(GuiGraphics g, int x, int y, int w, String label, int color, int mx, int my) {
        control(g, x, y, w, 27, label, mx, my, false, color | 0xFF000000);
        g.fill(x + w - 25, y + 6, x + w - 10, y + 21, 0xFF000000 | (color & 0xFFFFFF));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = px(), y = py();
        g.fill(x + 4, y + 5, x + 504, y + 345, 0x55000000);
        g.fill(x, y, x + 500, y + 340, PANEL);
        g.fill(x, y, x + 500, y + 3, ACCENT);
        g.drawString(font, Component.literal("OreVision  /  ESP"), x + 18, y + 14, WHITE, false);
        g.drawString(font, Component.literal("НАСТРОЙКА ПОДСВЕТКИ ИГРОКОВ И МОБОВ"), x + 18, y + 32, MUTED, false);
        g.fill(x + 16, y + 50, x + 484, y + 51, LINE);

        int left = x + 18, right = x + 258, top = y + 62;
        g.drawString(font, Component.literal("ОБЩИЕ ПАРАМЕТРЫ"), left, top, ACCENT, false);
        drawRangeSlider(g, left, top + 17, 220, OreVisionConfig.espRange, 16, 96);
        toggle(g, left, top + 54, 220, "Показывать имена", OreVisionConfig.espShowNames, mx, my);
        toggle(g, left, top + 87, 220, "Показывать расстояние", OreVisionConfig.espShowDistance, mx, my);
        colorControl(g, left, top + 120, 220, "Цвет игроков", OreVisionConfig.playerEspColor, mx, my);

        g.drawString(font, Component.literal("КАТЕГОРИИ МОБОВ"), right, top, ACCENT, false);
        toggle(g, right, top + 17, 224, "Мирные", OreVisionConfig.passiveMobsEspEnabled, mx, my);
        colorControl(g, right, top + 50, 224, "Цвет мирных", OreVisionConfig.passiveMobsEspColor, mx, my);
        toggle(g, right, top + 83, 224, "Нейтральные", OreVisionConfig.neutralMobsEspEnabled, mx, my);
        colorControl(g, right, top + 116, 224, "Цвет нейтральных", OreVisionConfig.neutralMobsEspColor, mx, my);
        toggle(g, right, top + 149, 224, "Враждебные", OreVisionConfig.hostileMobsEspEnabled, mx, my);
        colorControl(g, right, top + 182, 224, "Цвет враждебных", OreVisionConfig.hostileMobsEspColor, mx, my);

        control(g, x + 382, y + 302, 100, 24, "← Назад", mx, my, false, ACCENT);
    }

    private int nextColor(int color) {
        for (int i = 0; i < COLOR_OPTIONS.length; i++)
            if (COLOR_OPTIONS[i] == color) return COLOR_OPTIONS[(i + 1) % COLOR_OPTIONS.length];
        return COLOR_OPTIONS[0];
    }
    private int nextRange() {
        for (int i = 0; i < RANGE_OPTIONS.length; i++)
            if (RANGE_OPTIONS[i] == OreVisionConfig.espRange) return RANGE_OPTIONS[(i + 1) % RANGE_OPTIONS.length];
        return RANGE_OPTIONS[0];
    }
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = px(), y = py(), left = x + 18, right = x + 258, top = y + 62;
        if (inside(mx, my, x + 382, y + 302, 100, 24)) { if (minecraft != null) minecraft.setScreen(parent); return true; }
        if (inside(mx, my, left, top + 17, 220, 32)) {
            draggingRange = true;
            setRangeFromMouse(mx);
            return true;
        }
        if (inside(mx, my, left, top + 54, 220, 27)) OreVisionConfig.espShowNames = !OreVisionConfig.espShowNames;
        else if (inside(mx, my, left, top + 87, 220, 27)) OreVisionConfig.espShowDistance = !OreVisionConfig.espShowDistance;
        else if (inside(mx, my, left, top + 120, 220, 27)) OreVisionConfig.playerEspColor = nextColor(OreVisionConfig.playerEspColor);
        else if (inside(mx, my, right, top + 17, 224, 27)) OreVisionConfig.passiveMobsEspEnabled = !OreVisionConfig.passiveMobsEspEnabled;
        else if (inside(mx, my, right, top + 50, 224, 27)) OreVisionConfig.passiveMobsEspColor = nextColor(OreVisionConfig.passiveMobsEspColor);
        else if (inside(mx, my, right, top + 83, 224, 27)) OreVisionConfig.neutralMobsEspEnabled = !OreVisionConfig.neutralMobsEspEnabled;
        else if (inside(mx, my, right, top + 116, 224, 27)) OreVisionConfig.neutralMobsEspColor = nextColor(OreVisionConfig.neutralMobsEspColor);
        else if (inside(mx, my, right, top + 149, 224, 27)) OreVisionConfig.hostileMobsEspEnabled = !OreVisionConfig.hostileMobsEspEnabled;
        else if (inside(mx, my, right, top + 182, 224, 27)) OreVisionConfig.hostileMobsEspColor = nextColor(OreVisionConfig.hostileMobsEspColor);
        else return super.mouseClicked(mx, my, button);
        OreVisionConfig.save();
        return true;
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
