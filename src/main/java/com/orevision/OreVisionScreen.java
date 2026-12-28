package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.events.GuiEventListener;

public class OreVisionScreen extends Screen {
    private final Screen parent;
    private Page page = Page.HOME;

    private enum Page { HOME, XRAY }

    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int MUTED = 0xFF91A5BC;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int LINE = 0xFF304258;
    private static final int WHITE = 0xFFF3F7FC;

    private int panelX() { return Math.max(8, width / 2 - 210); }
    private int panelY() { return Math.max(8, height / 2 - 132); }

    public OreVisionScreen(Screen parent) {
        super(Component.literal("OreVision"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // The main menu uses custom-drawn controls, not vanilla Button widgets.
        clearWidgets();
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void drawControl(GuiGraphics g, int x, int y, int w, int h, String text,
                             int mouseX, int mouseY, boolean active, boolean accent) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        int fill = active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT);
        int edge = active || accent ? ACCENT : (hover ? 0xFF58718D : LINE);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 2, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        g.drawString(font, Component.literal(text), x + 10, y + (h - 8) / 2, active ? 0xFFFFFFFF : WHITE, false);
    }

    private void drawNavControl(GuiGraphics g, int x, int y, int w, int h, String text,
                                int mouseX, int mouseY, boolean active) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        int fill = active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT);
        int edge = active ? ACCENT : (hover ? 0xFF58718D : LINE);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 2, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        g.drawString(font, Component.literal(text), x + (w - font.width(text)) / 2,
            y + (h - 8) / 2, active ? 0xFFFFFFFF : WHITE, false);
    }

    private void drawToggle(GuiGraphics g, int x, int y, int w, String name, boolean enabled,
                            int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 30);
        g.fill(x, y, x + w, y + 30, hover ? 0xFF202F42 : PANEL_LIGHT);
        g.fill(x, y, x + 2, y + 30, enabled ? ACCENT : LINE);
        g.drawString(font, Component.literal(name), x + 12, y + 11, WHITE, false);
        int sx = x + w - 58;
        int sy = y + 7;
        int sw = 46;
        g.fill(sx, sy, sx + sw, sy + 16, enabled ? 0xFF176B83 : 0xFF394657);
        g.fill(enabled ? sx + 31 : sx + 2, sy + 2, enabled ? sx + 44 : sx + 15, sy + 14,
            enabled ? 0xFF7CE8FF : 0xFF9AA9B9);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Blur the world/menu first. The dim layer and glass panel are drawn afterwards,
        // so the blur stays behind the interface instead of covering its controls.
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);

        int x = panelX();
        int y = panelY();
        g.fill(x + 4, y + 5, x + 424, y + 269, 0x55000000);
        g.fill(x, y, x + 420, y + 264, PANEL);
        g.fill(x, y, x + 420, y + 3, ACCENT);
        g.fill(x + 12, y + 48, x + 408, y + 49, LINE);
        g.fill(x + 126, y + 58, x + 127, y + 248, LINE);
        g.fill(x + 12, y + 58, x + 114, y + 248, 0xAA0C1420);

        g.drawString(font, Component.literal("OreVision"), x + 16, y + 14, WHITE, false);
        g.drawString(font, Component.literal("CLIENT CONTROL CENTER"), x + 100, y + 17, MUTED, false);
        g.drawString(font, Component.literal("NEOFORGE 1.21.1"), x + 322, y + 17, ACCENT, false);
        g.drawString(font, Component.literal("РАЗДЕЛЫ"), x + 69 - font.width("РАЗДЕЛЫ") / 2, y + 59, MUTED, false);

        drawNavControl(g, x + 21, y + 78, 96, 25, "⌂  Главная", mx, my, page == Page.HOME);
        drawNavControl(g, x + 21, y + 108, 96, 25, "◈  X-Ray", mx, my, page == Page.XRAY);
        drawNavControl(g, x + 21, y + 138, 96, 25, "▦  Модули", mx, my, false);
        drawNavControl(g, x + 21, y + 168, 96, 25, "◇  Руды", mx, my, false);
        drawNavControl(g, x + 21, y + 198, 96, 25, "⌘  Клавиши", mx, my, false);
        drawNavControl(g, x + 21, y + 228, 96, 25, "▣  HUD", mx, my, false);

        int cx = x + 144;
        if (page == Page.HOME) {
            g.drawString(font, Component.literal("ОБЗОР"), cx, y + 60, ACCENT, false);
            g.drawString(font, Component.literal("БЫСТРОЕ УПРАВЛЕНИЕ"), cx, y + 78, WHITE, false);
            drawToggle(g, cx, y + 98, 250, "X-Ray", OreVisionConfig.xrayEnabled, mx, my);
            drawToggle(g, cx, y + 134, 250, "ESP игроков", OreVisionConfig.playersEnabled, mx, my);
            drawToggle(g, cx, y + 170, 250, "ESP мобов", OreVisionConfig.mobsEnabled, mx, my);
            g.drawString(font, Component.literal("Выбери функцию для быстрого переключения."), cx, y + 216, MUTED, false);
        } else {
            g.drawString(font, Component.literal("НАСТРОЙКИ X-RAY"), cx, y + 60, ACCENT, false);
            g.drawString(font, Component.literal("КОНТУР РУД"), cx, y + 78, WHITE, false);
            drawToggle(g, cx, y + 98, 250, "X-Ray", OreVisionConfig.xrayEnabled, mx, my);
            drawControl(g, cx, y + 138, 250, 30, "Толщина контура: " + OreVisionConfig.outlineWidth, mx, my, false, false);
            drawControl(g, cx, y + 174, 250, 30, "Настройки отображения руд  →", mx, my, false, true);
            g.drawString(font, Component.literal("Настрой видимость и стиль обводки."), cx, y + 216, MUTED, false);
        }

        drawControl(g, x + 306, y + 230, 96, 23, "Закрыть", mx, my, false, false);
        // No vanilla widgets: keep the custom interface crisp above the blurred backdrop.
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = panelX();
        int y = panelY();

        if (inside(mouseX, mouseY, x + 21, y + 78, 96, 25)) { page = Page.HOME; return true; }
        if (inside(mouseX, mouseY, x + 21, y + 108, 96, 25)) { page = Page.XRAY; return true; }
        if (inside(mouseX, mouseY, x + 21, y + 138, 96, 25)) {
            if (minecraft != null) minecraft.setScreen(new OreVisionModulesScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, x + 21, y + 168, 96, 25)) {
            if (minecraft != null) minecraft.setScreen(new OreVisionOresScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, x + 21, y + 198, 96, 25)) {
            if (minecraft != null) minecraft.setScreen(new OreVisionKeybindScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, x + 21, y + 228, 96, 25)) {
            if (minecraft != null) minecraft.setScreen(new OreVisionHudEditorScreen(this));
            return true;
        }

        int cx = x + 144;
        if (page == Page.HOME) {
            if (inside(mouseX, mouseY, cx, y + 98, 250, 30)) {
                OreVisionConfig.xrayEnabled = !OreVisionConfig.xrayEnabled;
            } else if (inside(mouseX, mouseY, cx, y + 134, 250, 30)) {
                OreVisionConfig.playersEnabled = !OreVisionConfig.playersEnabled;
            } else if (inside(mouseX, mouseY, cx, y + 170, 250, 30)) {
                OreVisionConfig.mobsEnabled = !OreVisionConfig.mobsEnabled;
            } else return closeIfClicked(mouseX, mouseY, x, y) || super.mouseClicked(mouseX, mouseY, button);
            OreVisionConfig.save();
            return true;
        } else {
            if (inside(mouseX, mouseY, cx, y + 98, 250, 30)) {
                OreVisionConfig.xrayEnabled = !OreVisionConfig.xrayEnabled;
            } else if (inside(mouseX, mouseY, cx, y + 138, 250, 30)) {
                OreVisionConfig.outlineWidth = OreVisionConfig.outlineWidth % 5 + 1;
            } else if (inside(mouseX, mouseY, cx, y + 174, 250, 30)) {
                if (minecraft != null) minecraft.setScreen(new OreVisionOresScreen(this));
                return true;
            } else return closeIfClicked(mouseX, mouseY, x, y) || super.mouseClicked(mouseX, mouseY, button);
            OreVisionConfig.save();
            return true;
        }
    }

    private boolean closeIfClicked(double mouseX, double mouseY, int x, int y) {
        if (inside(mouseX, mouseY, x + 306, y + 230, 96, 23)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}