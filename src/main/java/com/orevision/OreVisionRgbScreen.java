package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionRgbScreen extends Screen {
    private final Screen parent;
    private final int oreIndex;
    private EditBox red, green, blue;
    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int WHITE = 0xFFF3F7FC;
    private static final int MUTED = 0xFF91A5BC;

    public OreVisionRgbScreen(Screen parent, int oreIndex) {
        super(Component.literal("OreVision — RGB"));
        this.parent = parent;
        this.oreIndex = oreIndex;
    }

    @Override
    protected void init() {
        int x = width / 2 - 150;
        int y = height / 2 - 88;
        int color = OreVisionConfig.oreColors[oreIndex];
        red = new EditBox(font, x + 18, y + 70, 78, 22, Component.literal("R"));
        green = new EditBox(font, x + 111, y + 70, 78, 22, Component.literal("G"));
        blue = new EditBox(font, x + 204, y + 70, 78, 22, Component.literal("B"));
        for (EditBox box : new EditBox[]{red, green, blue}) {
            box.setMaxLength(3);
            box.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));
            addRenderableWidget(box);
        }
        red.setValue(Integer.toString((color >> 16) & 255));
        green.setValue(Integer.toString((color >> 8) & 255));
        blue.setValue(Integer.toString(color & 255));
        setInitialFocus(red);
    }

    private int channel(EditBox box) {
        try { return Math.max(0, Math.min(255, Integer.parseInt(box.getValue()))); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private void apply() {
        OreVisionConfig.oreColors[oreIndex] = (channel(red) << 16) | (channel(green) << 8) | channel(blue);
        OreVisionConfig.save();
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = width / 2 - 150, y = height / 2 - 88;
        g.fill(x + 3, y + 4, x + 303, y + 184, 0x55000000);
        g.fill(x, y, x + 300, y + 180, PANEL);
        g.fill(x, y, x + 300, y + 3, ACCENT);
        g.drawString(font, Component.literal("СВОЙ ЦВЕТ — RGB"), x + 18, y + 16, WHITE, false);
        g.drawString(font, Component.literal("От 0 до 255 для каждого канала"), x + 18, y + 37, MUTED, false);
        g.drawString(font, Component.literal("R"), x + 18, y + 58, 0xFFFF6868, false);
        g.drawString(font, Component.literal("G"), x + 111, y + 58, 0xFF68EF91, false);
        g.drawString(font, Component.literal("B"), x + 204, y + 58, 0xFF70A8FF, false);
        super.render(g, mx, my, partialTick);
        int preview = 0xFF000000 | (channel(red) << 16) | (channel(green) << 8) | channel(blue);
        g.fill(x + 18, y + 103, x + 282, y + 125, preview);
        g.fill(x + 18, y + 142, x + 132, y + 166, PANEL_LIGHT);
        g.drawCenteredString(font, Component.literal("Применить"), x + 75, y + 150, ACCENT);
        g.fill(x + 168, y + 142, x + 282, y + 166, PANEL_LIGHT);
        g.drawCenteredString(font, Component.literal("Отмена"), x + 225, y + 150, WHITE);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = width / 2 - 150, y = height / 2 - 88;
        if (button == 0 && mx >= x + 18 && mx <= x + 132 && my >= y + 142 && my <= y + 166) {
            apply();
            return true;
        }
        if (button == 0 && mx >= x + 168 && mx <= x + 282 && my >= y + 142 && my <= y + 166) {
            if (minecraft != null) minecraft.setScreen(parent);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        return false;
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
