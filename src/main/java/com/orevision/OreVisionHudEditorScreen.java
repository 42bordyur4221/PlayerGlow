package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Drag-and-drop editor for OreVision HUD widgets. */
public final class OreVisionHudEditorScreen extends Screen {
    private final Screen parent;
    private String dragging;
    private int dragOffsetX, dragOffsetY;
    private static final int PANEL = 0x990B1420, ACCENT = 0xFF35C8F4;
    private static final int TEXT = 0xFFF1F6FC, MUTED = 0xFF9CB0C5;

    public OreVisionHudEditorScreen(Screen parent) {
        super(Component.literal("OreVision — Редактор HUD"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x88050A12);
        g.fill(width / 2 - 190, 12, width / 2 + 190, 54, 0xE9141E2D);
        g.fill(width / 2 - 190, 12, width / 2 + 190, 14, ACCENT);
        g.drawCenteredString(font, "OreVision  /  РЕДАКТОР HUD", width / 2, 21, TEXT);
        g.drawCenteredString(font, "Перетаскивай мышкой • Shift — движение только по вертикали", width / 2, 37, MUTED);
        drawCoordinates(g, mx, my);
        drawArmor(g, mx, my);
        drawPotions(g, mx, my);
        int bx = width / 2 - 64, by = height - 34;
        boolean hover = inside(mx, my, bx, by, 128, 24);
        g.fill(bx, by, bx + 128, by + 24, hover ? 0xFF26364A : 0xE9141E2D);
        g.fill(bx, by, bx + 2, by + 24, ACCENT);
        g.drawCenteredString(font, "Сбросить позиции", bx + 64, by + 8, TEXT);
    }

    private void drawWidget(GuiGraphics g, String id, String label, int x, int y, int w, int h, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, h);
        int fill = id.equals(dragging) ? 0xCC17445A : (hover ? 0xCC26364A : PANEL);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 2, y + h, ACCENT);
        g.drawString(font, label, x + 8, y + 5, TEXT, true);
        g.drawString(font, "перетащи", x + 8, y + h - 13, MUTED, true);
    }

    private void drawCoordinates(GuiGraphics g, int mx, int my) {
        drawWidget(g, "coordinates", "XYZ  120.5 / 64.0 / -38.2",
            OreVisionConfig.hudCoordinatesX, OreVisionConfig.hudCoordinatesY, 174, 34, mx, my);
    }

    private void drawArmor(GuiGraphics g, int mx, int my) {
        int y = OreVisionConfig.hudArmorY < 0 ? height - 92 : OreVisionConfig.hudArmorY;
        drawWidget(g, "armor", "Броня  •  92%  78%  64%", OreVisionConfig.hudArmorX, y, 174, 34, mx, my);
    }

    private void drawPotions(GuiGraphics g, int mx, int my) {
        int x = OreVisionConfig.hudPotionsX < 0 ? width - 190 : OreVisionConfig.hudPotionsX;
        drawWidget(g, "potions", "Скорость  1:24  •  Сила  0:48", x, OreVisionConfig.hudPotionsY, 182, 34, mx, my);
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String hitWidget(double mx, double my) {
        if (inside(mx, my, OreVisionConfig.hudCoordinatesX, OreVisionConfig.hudCoordinatesY, 174, 34)) return "coordinates";
        int ay = OreVisionConfig.hudArmorY < 0 ? height - 92 : OreVisionConfig.hudArmorY;
        if (inside(mx, my, OreVisionConfig.hudArmorX, ay, 174, 34)) return "armor";
        int px = OreVisionConfig.hudPotionsX < 0 ? width - 190 : OreVisionConfig.hudPotionsX;
        if (inside(mx, my, px, OreVisionConfig.hudPotionsY, 182, 34)) return "potions";
        return null;
    }

    private int[] position(String id) {
        return switch (id) {
            case "coordinates" -> new int[]{OreVisionConfig.hudCoordinatesX, OreVisionConfig.hudCoordinatesY};
            case "armor" -> new int[]{OreVisionConfig.hudArmorX, OreVisionConfig.hudArmorY < 0 ? height - 92 : OreVisionConfig.hudArmorY};
            default -> new int[]{OreVisionConfig.hudPotionsX < 0 ? width - 190 : OreVisionConfig.hudPotionsX, OreVisionConfig.hudPotionsY};
        };
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int bx = width / 2 - 64, by = height - 34;
            if (inside(mx, my, bx, by, 128, 24)) {
                OreVisionConfig.hudCoordinatesX = 7; OreVisionConfig.hudCoordinatesY = 7;
                OreVisionConfig.hudArmorX = 7; OreVisionConfig.hudArmorY = -1;
                OreVisionConfig.hudPotionsX = -1; OreVisionConfig.hudPotionsY = 7;
                OreVisionConfig.save();
                return true;
            }
            dragging = hitWidget(mx, my);
            if (dragging != null) {
                int[] pos = position(dragging);
                dragOffsetX = (int) mx - pos[0]; dragOffsetY = (int) my - pos[1];
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null || button != 0) return super.mouseDragged(mx, my, button, dx, dy);
        int w = dragging.equals("potions") ? 182 : 174;
        int x = Math.max(0, Math.min(width - w, (int) mx - dragOffsetX));
        int y = Math.max(0, Math.min(height - 58, (int) my - dragOffsetY));

        // Holding either Shift key locks the widget's horizontal position.
        // Read the current position so Shift can also be pressed mid-drag.
        long window = Minecraft.getInstance().getWindow().getWindow();
        boolean shiftDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (shiftDown) x = position(dragging)[0];
        switch (dragging) {
            case "coordinates" -> { OreVisionConfig.hudCoordinatesX = x; OreVisionConfig.hudCoordinatesY = y; }
            case "armor" -> { OreVisionConfig.hudArmorX = x; OreVisionConfig.hudArmorY = y; }
            case "potions" -> { OreVisionConfig.hudPotionsX = x; OreVisionConfig.hudPotionsY = y; }
        }
        OreVisionConfig.save();
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && dragging != null) { dragging = null; return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
