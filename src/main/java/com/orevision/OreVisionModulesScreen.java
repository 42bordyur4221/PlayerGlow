package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Dynamic module browser backed by OreVisionModuleManager. */
public class OreVisionModulesScreen extends Screen {
    private final Screen parent;
    private static final int PANEL = 0xE9141E2D, LIGHT = 0xFF1D2A3B;
    private static final int ACCENT = 0xFF35C8F4, LINE = 0xFF304258;
    private static final int WHITE = 0xFFF3F7FC, MUTED = 0xFF91A5BC;

    public OreVisionModulesScreen(Screen parent) {
        super(Component.literal("OreVision — Модули"));
        this.parent = parent;
    }

    private int px() { return Math.max(8, width / 2 - 210); }
    private int panelHeight() { return Math.min(height - 16, 116 + OreVisionModuleManager.all().size() * 32); }
    private int py() { return Math.max(8, (height - panelHeight()) / 2); }
    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override protected void init() { clearWidgets(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Crisp translucent UI: keep the game world sharp behind glass.
        g.fill(0, 0, width, height, 0x66050A12);
        g.fill(0, 0, width, height, 0x66050A12);
        int x = px(), y = py();
        g.fill(x + 4, y + 5, x + 424, y + panelHeight() + 5, 0x55000000);
        g.fill(x, y, x + 420, y + panelHeight(), 0xC9161822);
        OreVisionGlass.panel(g, x, y, 420, panelHeight(), 18, 0x261D2030);
        OreVisionGlass.accent(g, x, y, 420);
        g.fill(x, y, x + 420, y + 2, 0x889B8CFF);
        g.drawString(font, Component.literal("OreVision  /  MODULES"), x + 16, y + 12, WHITE, false);
        g.drawString(font, Component.literal("ВКЛЮЧАЙ ФУНКЦИИ И ОТКРЫВАЙ ИХ НАСТРОЙКИ"), x + 16, y + 29, MUTED, false);
        g.fill(x + 12, y + 45, x + 408, y + 46, LINE);

        String profile = OreVisionProfileManager.activeProfile();
        String profileName = switch (profile) {
            case "mine" -> "Шахта";
            case "explore" -> "Исследование";
            case "survival" -> "Выживание";
            default -> "Собственный";
        };
        boolean profileHover = inside(mx, my, x + 16, y + 52, 388, 24);
        OreVisionGlass.card(g, x + 16, y + 52, 388, 24, profileHover ? 0xFF26364A : LIGHT, profileHover);
        g.drawString(font, Component.literal("Профиль: " + profileName + "   •   нажми, чтобы сменить"), x + 27, y + 60, WHITE, false);

        int index = 0;
        for (OreVisionModule module : OreVisionModuleManager.all()) {
            int rowY = y + 78 + index * 32;
            boolean enabled = module.isEnabled();
            boolean hover = inside(mx, my, x + 16, rowY, 388, 28);
            OreVisionGlass.card(g, x + 16, rowY, 388, 28, hover ? 0xB9444058 : 0x9F252936, hover);
            
            g.drawString(font, Component.literal(module.name()), x + 28, rowY + 3, WHITE, false);
            g.drawString(font, Component.literal(module.description()), x + 28, rowY + 15, MUTED, false);
            g.fill(x + 276, rowY + 4, x + 326, rowY + 24, enabled ? 0xFF176B83 : 0xFF394657);
            g.drawCenteredString(font, Component.literal(enabled ? "ON" : "OFF"), x + 301, rowY + 10, enabled ? 0xFFFFFFFF : MUTED);
            g.fill(x + 334, rowY + 4, x + 394, rowY + 24, 0xFF101B29);
            g.drawCenteredString(font, Component.literal("Настройки"), x + 364, rowY + 10, ACCENT);
            index++;
        }

        int footerY = y + panelHeight() - 27;
        g.drawString(font, Component.literal("Настройки модулей сохраняются отдельно от профилей."), x + 18, footerY + 7, MUTED, false);
        boolean backHover = inside(mx, my, x + 306, y + panelHeight() - 31, 98, 23);
        OreVisionGlass.button(g, x + 306, y + panelHeight() - 31, 98, 23, backHover, ACCENT);
        
        g.drawCenteredString(font, Component.literal("Назад"), x + 355, y + panelHeight() - 23, WHITE);
    }

    private void cycleProfile() {
        String current = OreVisionProfileManager.activeProfile();
        String next = switch (current) {
            case "mine" -> "explore";
            case "explore" -> "survival";
            case "survival" -> "custom";
            default -> "mine";
        };
        if ("custom".equals(next)) OreVisionProfileManager.saveCurrent(next);
        else OreVisionProfileManager.apply(next);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = px(), y = py();
        if (inside(mx, my, x + 306, y + panelHeight() - 31, 98, 23)) {
            if (minecraft != null) minecraft.setScreen(parent);
            return true;
        }
        if (inside(mx, my, x + 16, y + 52, 388, 24)) {
            cycleProfile();
            return true;
        }
        int index = 0;
        for (OreVisionModule module : OreVisionModuleManager.all()) {
            int rowY = y + 78 + index * 32;
            if (inside(mx, my, x + 16, rowY, 388, 28)) {
                if (inside(mx, my, x + 334, rowY + 4, 60, 20)) {
                    if (minecraft != null) {
                        if ("combat".equals(module.id())) minecraft.setScreen(new OreVisionCombatScreen(this));\n                        else if ("xray".equals(module.id())) minecraft.setScreen(new OreVisionOresScreen(this));
                        else if ("auto_miner".equals(module.id())) minecraft.setScreen(new OreVisionAutoMinerScreen(this));
                        else if ("sixth_sense".equals(module.id())) minecraft.setScreen(OreVisionSixthSenseScreen.create(this));
                        else if (module.category() == OreVisionModule.Category.HUD) minecraft.setScreen(new OreVisionHudEditorScreen(this));
                        else minecraft.setScreen(new OreVisionEspScreen(this));
                    }
                } else {
                    module.toggle();
                    OreVisionProfileManager.saveCurrent("custom");
                }
                return true;
            }
            index++;
        }
        return true;
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
