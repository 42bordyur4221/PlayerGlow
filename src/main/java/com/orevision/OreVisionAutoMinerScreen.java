package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small settings panel for AutoMiner's loaded-world search radius. */
public final class OreVisionAutoMinerScreen extends Screen {
    private final Screen parent;
    public OreVisionAutoMinerScreen(Screen parent) {
        super(Component.literal("PROVision — AutoMiner"));
        this.parent = parent;
    }
    private int left() { return width / 2 - 170; }
    private int top() { return height / 2 - 92; }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        g.fill(0, 0, width, height, 0x66050A12);
        int x = left(), y = top();
        g.fill(x + 4, y + 5, x + 344, y + 194, 0x55000000);
        g.fill(x, y, x + 340, y + 190, 0xE9161822);
        OreVisionGlass.panel(g, x, y, 340, 190, 18, 0x261D2030);
        OreVisionGlass.accent(g, x, y, 340);
        g.drawString(font, Component.literal("PROVision  /  AUTOMINER"), x + 16, y + 14, 0xFFF3F7FC, false);
        g.drawString(font, Component.literal("Автоматическая прокладка прохода к выбранной руде"), x + 16, y + 35, 0xFF91A5BC, false);
        g.drawString(font, Component.literal("Дальность поиска: " + OreVisionConfig.autoMinerRange + " блоков"), x + 24, y + 72, 0xFFF3F7FC, false);
        g.fill(x + 24, y + 96, x + 62, y + 128, mx >= x + 24 && mx <= x + 62 && my >= y + 96 && my <= y + 128 ? 0xFF41435A : 0xFF292D3B);
        g.drawCenteredString(font, Component.literal("−"), x + 43, y + 108, 0xFFFFFFFF);
        g.fill(x + 278, y + 96, x + 316, y + 128, mx >= x + 278 && mx <= x + 316 && my >= y + 96 && my <= y + 128 ? 0xFF41435A : 0xFF292D3B);
        g.drawCenteredString(font, Component.literal("+"), x + 297, y + 108, 0xFFFFFFFF);
        g.drawString(font, Component.literal("Добывает только руды, включённые в X-Ray."), x + 24, y + 145, 0xFF91A5BC, false);
        g.drawString(font, Component.literal("Пока работает по прямому горизонтальному проходу."), x + 24, y + 158, 0xFF91A5BC, false);
        g.fill(x + 232, y + 166, x + 316, y + 184, 0xFF303548);
        g.drawCenteredString(font, Component.literal("Назад"), x + 274, y + 171, 0xFFF3F7FC);
    }
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = left(), y = top();
        if (inside(mx, my, x + 24, y + 96, 38, 32)) {
            OreVisionConfig.autoMinerRange = Math.max(8, OreVisionConfig.autoMinerRange - 4);
            OreVisionConfig.save();
            return true;
        }
        if (inside(mx, my, x + 278, y + 96, 38, 32)) {
            OreVisionConfig.autoMinerRange = Math.min(48, OreVisionConfig.autoMinerRange + 4);
            OreVisionConfig.save();
            return true;
        }
        if (inside(mx, my, x + 232, y + 166, 84, 18)) {
            if (minecraft != null) minecraft.setScreen(parent);
            return true;
        }
        return true;
    }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
