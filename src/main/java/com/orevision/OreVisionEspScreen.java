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

    private int px() { return Math.max(8, width / 2 - 210); }
    private int py() { return Math.max(8, height / 2 - 165); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private void control(GuiGraphics g, int x, int y, int w, int h, String label,
                         int mx, int my, boolean active, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        OreVisionGlass.card(g, x, y, w, h, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT), active || hover);
        g.drawString(font, Component.literal(label), x + 10, y + (h - 8) / 2, WHITE, false);
    }
    private void toggle(GuiGraphics g, int x, int y, int w, String label, boolean enabled, int mx, int my) {
        control(g, x, y, w, 22, label, mx, my, enabled, enabled ? ACCENT : LINE);
        int sx = x + w - 49;
        g.fill(sx, y + 4, sx + 38, y + 18, enabled ? 0xFF176B83 : 0xFF394657);
        g.fill(enabled ? sx + 25 : sx + 2, y + 6, enabled ? sx + 36 : sx + 13, y + 16,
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
        int start = px() + 16 + 12, end = px() + 16 + 188 - 14;
        double ratio = Math.max(0.0, Math.min(1.0, (mouseX - start) / (double)(end - start)));
        OreVisionConfig.espRange = 16 + (int)Math.round(ratio * 80);
        OreVisionConfig.save();
    }
    private void colorControl(GuiGraphics g, int x, int y, int w, String label, int color, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, 22);
        OreVisionGlass.card(g, x, y, w, 22, hover ? 0xFF26364A : PANEL_LIGHT, hover);
        g.drawString(font, Component.literal(label), x + 10, y + 7, WHITE, false);
        OreVisionGlass.rounded(g, x + w - 25, y + 1, 20, 20, 10, LINE);
        OreVisionGlass.rounded(g, x + w - 23, y + 3, 16, 16, 8, 0xFF000000 | (color & 0xFFFFFF));
    }

    private void mobCategory(GuiGraphics g, int x, int y, int w, String label,
                              boolean enabled, int color, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, 34);
        OreVisionGlass.card(g, x, y, w, 34, hover ? 0xFF26364A : PANEL_LIGHT, hover);
        g.drawString(font, Component.literal(label), x + 10, y + 13, WHITE, false);
        int sx = x + w - 78;
        g.fill(sx, y + 9, sx + 32, y + 25, enabled ? 0xFF176B83 : 0xFF394657);
        g.fill(enabled ? sx + 20 : sx + 2, y + 11, enabled ? sx + 30 : sx + 12, y + 23,
            enabled ? 0xFF7CE8FF : 0xFF9AA9B9);
        OreVisionGlass.rounded(g, x + w - 31, y + 6, 22, 22, 11, LINE);
        OreVisionGlass.rounded(g, x + w - 28, y + 9, 16, 16, 8, 0xFF000000 | (color & 0xFFFFFF));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Crisp translucent UI: keep the game world sharp behind glass.
        g.fill(0, 0, width, height, 0x66050A12);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = px(), y = py();
        g.fill(x + 4, y + 5, x + 424, y + 335, 0x55000000);
        g.fill(x, y, x + 420, y + 330, 0xC9161822);
        OreVisionGlass.panel(g, x, y, 420, 330, 20, 0xD9161822);
        OreVisionGlass.accent(g, x, y, 420);
        g.fill(x, y, x + 420, y + 2, 0x889B8CFF);
        g.drawString(font, Component.literal("OreVision  /  ESP"), x + 16, y + 12, WHITE, false);
        g.drawString(font, Component.literal("ПОДСВЕТКА ИГРОКОВ И МОБОВ"), x + 16, y + 29, MUTED, false);
        g.fill(x + 12, y + 45, x + 408, y + 46, LINE);

        int left = x + 16, right = x + 216, top = y + 53;
        g.drawString(font, Component.literal("ОБЩИЕ ПАРАМЕТРЫ"), left, top, ACCENT, false);
        drawRangeSlider(g, left, top + 13, 188, OreVisionConfig.espRange, 16, 96);
        toggle(g, left, top + 47, 188, "Показывать имена", OreVisionConfig.espShowNames, mx, my);
        toggle(g, left, top + 73, 188, "Показывать расстояние", OreVisionConfig.espShowDistance, mx, my);
        colorControl(g, left, top + 99, 188, "Цвет игроков", OreVisionConfig.playerEspColor, mx, my);
        toggle(g, left, top + 125, 188, "Показывать наблюдателей", OreVisionConfig.spectatorsEspEnabled, mx, my);
        colorControl(g, left, top + 151, 188, "Цвет наблюдателей", OreVisionConfig.spectatorEspColor, mx, my);
        toggle(g, left, top + 177, 188, "Показывать режим игры", OreVisionConfig.espShowGameMode, mx, my);
        colorControl(g, left, top + 203, 188, "Цвет выживания", OreVisionConfig.survivalEspColor, mx, my);
        colorControl(g, left, top + 229, 188, "Цвет креатива", OreVisionConfig.creativeEspColor, mx, my);

        g.drawString(font, Component.literal("КАТЕГОРИИ МОБОВ"), right, top, ACCENT, false);
        mobCategory(g, right, top + 13, 188, "Мирные", OreVisionConfig.passiveMobsEspEnabled, OreVisionConfig.passiveMobsEspColor, mx, my);
        mobCategory(g, right, top + 57, 188, "Нейтральные", OreVisionConfig.neutralMobsEspEnabled, OreVisionConfig.neutralMobsEspColor, mx, my);
        mobCategory(g, right, top + 101, 188, "Враждебные", OreVisionConfig.hostileMobsEspEnabled, OreVisionConfig.hostileMobsEspColor, mx, my);
        toggle(g, right, top + 145, 188, "Расстояние до мобов", OreVisionConfig.espShowMobDistance, mx, my);

        control(g, x + 306, y + 296, 96, 23, "← Назад", mx, my, false, ACCENT);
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
        int x = px(), y = py(), left = x + 16, right = x + 216, top = y + 53;
        if (inside(mx, my, x + 306, y + 296, 96, 23)) { if (minecraft != null) minecraft.setScreen(parent); return true; }
        if (inside(mx, my, left, top + 13, 188, 30)) {
            draggingRange = true;
            setRangeFromMouse(mx);
            return true;
        }
        if (inside(mx, my, left, top + 47, 188, 22)) OreVisionConfig.espShowNames = !OreVisionConfig.espShowNames;
        else if (inside(mx, my, left, top + 73, 188, 22)) OreVisionConfig.espShowDistance = !OreVisionConfig.espShowDistance;
        else if (inside(mx, my, left, top + 99, 188, 22)) OreVisionConfig.playerEspColor = nextColor(OreVisionConfig.playerEspColor);
        else if (inside(mx, my, left, top + 125, 188, 22)) OreVisionConfig.spectatorsEspEnabled = !OreVisionConfig.spectatorsEspEnabled;
        else if (inside(mx, my, left, top + 151, 188, 22)) OreVisionConfig.spectatorEspColor = nextColor(OreVisionConfig.spectatorEspColor);
        else if (inside(mx, my, left, top + 177, 188, 22)) OreVisionConfig.espShowGameMode = !OreVisionConfig.espShowGameMode;
        else if (inside(mx, my, left, top + 203, 188, 22)) OreVisionConfig.survivalEspColor = nextColor(OreVisionConfig.survivalEspColor);
        else if (inside(mx, my, left, top + 229, 188, 22)) OreVisionConfig.creativeEspColor = nextColor(OreVisionConfig.creativeEspColor);
        else if (inside(mx, my, right, top + 13, 188, 34)) {
            if (inside(mx, my, right + 156, top + 20, 22, 20)) OreVisionConfig.passiveMobsEspColor = nextColor(OreVisionConfig.passiveMobsEspColor);
            else OreVisionConfig.passiveMobsEspEnabled = !OreVisionConfig.passiveMobsEspEnabled;
        }
        else if (inside(mx, my, right, top + 57, 188, 34)) {
            if (inside(mx, my, right + 156, top + 64, 22, 20)) OreVisionConfig.neutralMobsEspColor = nextColor(OreVisionConfig.neutralMobsEspColor);
            else OreVisionConfig.neutralMobsEspEnabled = !OreVisionConfig.neutralMobsEspEnabled;
        }
        else if (inside(mx, my, right, top + 101, 188, 34)) {
            if (inside(mx, my, right + 156, top + 108, 22, 20)) OreVisionConfig.hostileMobsEspColor = nextColor(OreVisionConfig.hostileMobsEspColor);
            else OreVisionConfig.hostileMobsEspEnabled = !OreVisionConfig.hostileMobsEspEnabled;
        }
        else if (inside(mx, my, right, top + 145, 188, 22)) OreVisionConfig.espShowMobDistance = !OreVisionConfig.espShowMobDistance;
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
