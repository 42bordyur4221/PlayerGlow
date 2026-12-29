package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class OreVisionKeybindScreen extends Screen {
    private final Screen parent;
    private int waitingFor = -1;
    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int MUTED = 0xFF91A5BC;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int LINE = 0xFF304258;
    private static final int WHITE = 0xFFF3F7FC;
    private static final String[] IDS = {"menu", "xray", "player_esp", "freecam", "flyhack"};
    private static final String[] NAMES = {"Открыть меню OreVision", "Переключить X-Ray", "Переключить ESP игроков", "Свободная камера FreeCam", "Полёт персонажа FlyHack"};

    private int panelX() { return Math.max(8, width / 2 - 210); }
    private int panelY() { return Math.max(8, height / 2 - 168); }

    public OreVisionKeybindScreen(Screen parent) {
        super(Component.literal("OreVision — Настройка клавиш"));
        this.parent = parent;
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String keyName(int index) {
        if (index == 0) return OreVisionClient.OPEN_MENU.getKey().getDisplayName().getString();
        return OreVisionHotkeys.displayName(IDS[index]);
    }

    private void applyKeyboard(int index, int keyCode, int scanCode) {
        if (index == 0) {
            OreVisionClient.OPEN_MENU.setKey(InputConstants.getKey(keyCode, scanCode));
            net.minecraft.client.KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        } else {
            OreVisionHotkeys.set(IDS[index], keyCode, false);
        }
        waitingFor = -1;
    }

    private void applyMouse(int index, int button) {
        if (index == 0) {
            OreVisionClient.OPEN_MENU.setKey(InputConstants.Type.MOUSE.getOrCreate(button));
            net.minecraft.client.KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        } else {
            OreVisionHotkeys.set(IDS[index], button, true);
        }
        waitingFor = -1;
    }

    private void resetBinding(int index) {
        if (index == 0) {
            OreVisionClient.OPEN_MENU.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_HOME));
            net.minecraft.client.KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        } else {
            OreVisionHotkeys.reset(IDS[index]);
        }
        waitingFor = -1;
    }

    private void restoreDefaults() {
        for (int i = 0; i < IDS.length; i++) resetBinding(i);
        waitingFor = -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Crisp translucent UI: keep the game world sharp behind glass.
        g.fill(0, 0, width, height, 0x66050A12);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = panelX();
        int y = panelY();

        g.fill(x + 4, y + 5, x + 424, y + 341, 0x55000000);
        g.fill(x, y, x + 420, y + 336, 0xC9161822);
        OreVisionGlass.panel(g, x, y, 420, 336, 18, 0x261D2030);
        OreVisionGlass.accent(g, x, y, 420);
        g.fill(x, y, x + 420, y + 2, 0x889B8CFF);
        g.fill(x + 12, y + 48, x + 408, y + 49, LINE);

        g.drawString(font, Component.literal("OreVision"), x + 16, y + 14, WHITE, false);
        g.drawString(font, Component.literal("НАСТРОЙКА КЛАВИШ"), x + 144, y + 17, ACCENT, false);
        g.drawString(font, Component.literal("Нажми на действие, затем клавишу или кнопку мыши."), x + 18, y + 58, MUTED, false);

        for (int i = 0; i < IDS.length; i++) {
            int rowY = y + 78 + i * 36;
            boolean active = waitingFor == i;
            boolean hover = inside(mx, my, x + 18, rowY, 384, 32);
            g.fill(x + 18, rowY, x + 402, rowY + 32, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT));
            g.fill(x + 18, rowY, x + 20, rowY + 32, active ? ACCENT : LINE);
            g.drawString(font, Component.literal(NAMES[i]), x + 30, rowY + 12, WHITE, false);
            g.fill(x + 258, rowY + 5, x + 280, rowY + 27, 0xFF101B29);
            g.drawCenteredString(font, Component.literal("↺"), x + 269, rowY + 12, MUTED);
            String value = active ? "НАЖМИ КЛАВИШУ..." : keyName(i);
            int valueWidth = font.width(value);
            g.fill(x + 286, rowY + 5, x + 390, rowY + 27, active ? 0xFF176B83 : 0xFF101B29);
            g.drawString(font, Component.literal(value), x + 338 - valueWidth / 2, rowY + 12, active ? 0xFFFFFFFF : ACCENT, false);
        }

        boolean resetHover = inside(mx, my, x + 18, y + 290, 174, 28);
        boolean backHover = inside(mx, my, x + 306, y + 290, 96, 28);
        g.fill(x + 18, y + 290, x + 192, y + 318, resetHover ? 0xFF26364A : PANEL_LIGHT);
        g.fill(x + 18, y + 290, x + 20, y + 318, LINE);
        g.drawString(font, Component.literal("Сбросить по умолчанию"), x + 28, y + 300, WHITE, false);
        g.fill(x + 306, y + 290, x + 402, y + 318, backHover ? 0xFF26364A : PANEL_LIGHT);
        g.fill(x + 306, y + 290, x + 308, y + 318, ACCENT);
        g.drawString(font, Component.literal("Назад"), x + 339, y + 300, WHITE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (waitingFor >= 0) {
            applyMouse(waitingFor, button);
            return true;
        }
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = panelX();
        int y = panelY();
        for (int i = 0; i < IDS.length; i++) {
            int rowY = y + 78 + i * 36;
            if (inside(mouseX, mouseY, x + 258, rowY + 5, 22, 22)) {
                resetBinding(i);
                return true;
            }
            if (inside(mouseX, mouseY, x + 18, rowY, 384, 32)) {
                waitingFor = i;
                return true;
            }
        }
        if (inside(mouseX, mouseY, x + 18, y + 290, 174, 28)) {
            restoreDefaults();
            return true;
        }
        if (inside(mouseX, mouseY, x + 306, y + 290, 96, 28)) {
            onClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waitingFor >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) waitingFor = -1;
            else applyKeyboard(waitingFor, keyCode, scanCode);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        waitingFor = -1;
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}