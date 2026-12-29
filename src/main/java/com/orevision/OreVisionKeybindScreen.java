package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class OreVisionKeybindScreen extends Screen {
    private final Screen parent;
    private KeyMapping waitingFor;
    private static final int PANEL = 0xE9141E2D;
    private static final int PANEL_LIGHT = 0xFF1D2A3B;
    private static final int MUTED = 0xFF91A5BC;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int LINE = 0xFF304258;
    private static final int WHITE = 0xFFF3F7FC;

    private int panelX() { return Math.max(8, width / 2 - 210); }
    private int panelY() { return Math.max(8, height / 2 - 168); }

    public OreVisionKeybindScreen(Screen parent) {
        super(Component.literal("OreVision — Настройка клавиш"));
        this.parent = parent;
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private KeyMapping[] mappings() {
        return new KeyMapping[] { OreVisionClient.OPEN_MENU, OreVisionClient.TOGGLE_XRAY, OreVisionClient.TOGGLE_ESP, OreVisionClient.TOGGLE_FREECAM, OreVisionClient.TOGGLE_FLYHACK };
    }

    private String keyName(KeyMapping mapping) {
        return mapping.getKey().getDisplayName().getString();
    }

    private void applyBinding(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        waitingFor = null;
    }

    private InputConstants.Key defaultKey(KeyMapping mapping) {
        if (mapping == OreVisionClient.OPEN_MENU) return InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_HOME);
        if (mapping == OreVisionClient.TOGGLE_XRAY) return InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_5);
        if (mapping == OreVisionClient.TOGGLE_ESP) return InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_4);
        if (mapping == OreVisionClient.TOGGLE_FREECAM) return InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_G);
        return InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_V);
    }

    private void resetBinding(KeyMapping mapping) {
        mapping.setKey(defaultKey(mapping));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        waitingFor = null;
    }

    private void restoreDefaults() {
        OreVisionClient.OPEN_MENU.setKey(defaultKey(OreVisionClient.OPEN_MENU));
        OreVisionClient.TOGGLE_XRAY.setKey(defaultKey(OreVisionClient.TOGGLE_XRAY));
        OreVisionClient.TOGGLE_ESP.setKey(defaultKey(OreVisionClient.TOGGLE_ESP));
        OreVisionClient.TOGGLE_FREECAM.setKey(defaultKey(OreVisionClient.TOGGLE_FREECAM));
        OreVisionClient.TOGGLE_FLYHACK.setKey(defaultKey(OreVisionClient.TOGGLE_FLYHACK));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        waitingFor = null;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBlurredBackground(partialTick);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = panelX();
        int y = panelY();

        g.fill(x + 4, y + 5, x + 424, y + 341, 0x55000000);
        g.fill(x, y, x + 420, y + 336, PANEL);
        g.fill(x, y, x + 420, y + 3, ACCENT);
        g.fill(x + 12, y + 48, x + 408, y + 49, LINE);

        g.drawString(font, Component.literal("OreVision"), x + 16, y + 14, WHITE, false);
        g.drawString(font, Component.literal("НАСТРОЙКА КЛАВИШ"), x + 144, y + 17, ACCENT, false);
        g.drawString(font, Component.literal("Нажми на действие, затем клавишу или кнопку мыши."), x + 18, y + 58, MUTED, false);

        KeyMapping[] keys = mappings();
        String[] names = { "Открыть меню", "Переключить X-Ray", "Переключить ESP игроков", "Свободная камера FreeCam", "Полёт персонажа FlyHack" };
        for (int i = 0; i < keys.length; i++) {
            int rowY = y + 78 + i * 36;
            boolean active = waitingFor == keys[i];
            boolean hover = inside(mx, my, x + 18, rowY, 384, 32);
            g.fill(x + 18, rowY, x + 402, rowY + 32, active ? 0xFF203C50 : (hover ? 0xFF26364A : PANEL_LIGHT));
            g.fill(x + 18, rowY, x + 20, rowY + 32, active ? ACCENT : LINE);
            g.drawString(font, Component.literal(names[i]), x + 30, rowY + 12, WHITE, false);
            g.fill(x + 258, rowY + 5, x + 280, rowY + 27, 0xFF101B29);
            g.drawCenteredString(font, Component.literal("↺"), x + 269, rowY + 12, MUTED);
            String value = active ? "НАЖМИ КЛАВИШУ..." : keyName(keys[i]);
            int valueWidth = font.width(value);
            g.fill(x + 286, rowY + 5, x + 390, rowY + 27, active ? 0xFF176B83 : 0xFF101B29);
            g.drawString(font, Component.literal(value), x + 338 - valueWidth / 2, rowY + 12, active ? 0xFFFFFFFF : ACCENT, false);
        }

        boolean resetHover = inside(mx, my, x + 18, y + 290, 174, 28);
        boolean backHover = inside(mx, my, x + 306, y + 290, 96, 28);
        g.fill(x + 18, y + 290, x + 192, y + 318, resetHover ? 0xFF26364A : PANEL_LIGHT);
        g.fill(x + 18, y + 290, x + 20, y + 318, LINE);
        g.drawString(font, Component.literal("Сбросить по умолчанию"), x + 28, y + 300, WHITE, false);
        g.fill(x + 306, y + 254, x + 402, y + 282, backHover ? 0xFF26364A : PANEL_LIGHT);
        g.fill(x + 306, y + 290, x + 308, y + 318, ACCENT);
        g.drawString(font, Component.literal("Назад"), x + 339, y + 300, WHITE, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (waitingFor != null) {
            applyBinding(waitingFor, InputConstants.Type.MOUSE.getOrCreate(button));
            return true;
        }
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = panelX();
        int y = panelY();
        for (int i = 0; i < 5; i++) {
            int rowY = y + 78 + i * 36;
            if (inside(mouseX, mouseY, x + 258, rowY + 5, 22, 22)) {
                resetBinding(mappings()[i]);
                return true;
            }
            if (inside(mouseX, mouseY, x + 18, rowY, 384, 32)) {
                waitingFor = mappings()[i];
                return true;
            }
        }
        if (inside(mouseX, mouseY, x + 18, y + 254, 174, 28)) {
            restoreDefaults();
            return true;
        }
        if (inside(mouseX, mouseY, x + 306, y + 254, 96, 28)) {
            onClose();
            return true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waitingFor != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                waitingFor = null;
            } else {
                applyBinding(waitingFor, InputConstants.getKey(keyCode, scanCode));
            }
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
        waitingFor = null;
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
