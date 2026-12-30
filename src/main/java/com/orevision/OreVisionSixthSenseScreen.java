package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings for the client-side Sixth Sense gaze detector. */
public final class OreVisionSixthSenseScreen extends Screen {
    private final Screen parent;
    private OreVisionSixthSenseScreen(Screen parent) {
        super(Component.literal("PROVision — Sixth Sense"));
        this.parent = parent;
    }

    public static Screen create(Screen parent) { return new OreVisionSixthSenseScreen(parent); }

    private int left() { return width / 2 - 160; }
    private int top() { return height / 2 - 82; }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        g.fill(0, 0, width, height, 0x66050A12);
        int x = left(), y = top();
        g.fill(x + 4, y + 5, x + 324, y + 174, 0x55000000);
        g.fill(x, y, x + 320, y + 170, 0xE9161822);
        OreVisionGlass.panel(g, x, y, 320, 170, 18, 0x261D2030);
        OreVisionGlass.accent(g, x, y, 320);
        g.drawString(font, Component.literal("PROVision  /  SIXTH SENSE"), x + 16, y + 14, 0xFFF3F7FC, false);
        g.drawString(font, Component.literal("Обнаружение игроков, направивших взгляд на тебя"), x + 16, y + 35, 0xFF91A5BC, false);
        g.drawString(font, Component.literal("Дальность обнаружения"), x + 20, y + 68, 0xFFF3F7FC, false);
        g.fill(x + 20, y + 88, x + 56, y + 116, mx >= x + 20 && mx <= x + 56 && my >= y + 88 && my <= y + 116 ? 0xFF41435A : 0xFF292D3B);
        g.drawCenteredString(font, Component.literal("−"), x + 38, y + 98, 0xFFFFFFFF);
        g.fill(x + 92, y + 88, x + 228, y + 116, 0xFF202431);
        g.drawCenteredString(font, Component.literal(OreVisionConfig.sixthSenseRange + " блоков"), x + 160, y + 98, 0xFFF3F7FC);
        g.fill(x + 264, y + 88, x + 300, y + 116, mx >= x + 264 && mx <= x + 300 && my >= y + 88 && my <= y + 116 ? 0xFF41435A : 0xFF292D3B);
        g.drawCenteredString(font, Component.literal("+"), x + 282, y + 98, 0xFFFFFFFF);
        g.drawString(font, Component.literal("Проверка выполняется по направлению головы и хитбоксу."), x + 20, y + 130, 0xFF91A5BC, false);
        g.fill(x + 216, y + 143, x + 300, y + 163, 0xFF303548);
        g.drawCenteredString(font, Component.literal("Назад"), x + 258, y + 149, 0xFFF3F7FC);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = left(), y = top();
        if (inside(mx, my, x + 20, y + 88, 36, 28)) {
            OreVisionConfig.sixthSenseRange = Math.max(8, OreVisionConfig.sixthSenseRange - 8);
            OreVisionConfig.save();
            return true;
        }
        if (inside(mx, my, x + 264, y + 88, 36, 28)) {
            OreVisionConfig.sixthSenseRange = Math.min(96, OreVisionConfig.sixthSenseRange + 8);
            OreVisionConfig.save();
            return true;
        }
        if (inside(mx, my, x + 216, y + 143, 84, 20)) {
            if (minecraft != null) minecraft.setScreen(parent);
            return true;
        }
        return true;
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
