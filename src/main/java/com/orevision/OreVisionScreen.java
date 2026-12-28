package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionScreen extends Screen {
    private final Screen parent;
    private Page page = Page.HOME;

    private enum Page { HOME, XRAY }

    private static final int BG = 0xF00D1420;
    private static final int PANEL = 0xFF151F2E;
    private static final int MUTED = 0xFF91A5BC;
    private static final int ACCENT = 0xFF35C8F4;
    private static final int LINE = 0xFF29394D;

    public OreVisionScreen(Screen parent) {
        super(Component.literal("OreVision"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        int panelX = Math.max(8, width / 2 - 190);
        int panelY = Math.max(8, height / 2 - 118);
        int sideX = panelX + 12;
        int contentX = panelX + 132;
        int top = panelY + 66;

        addRenderableWidget(navButton("⌂  Главная", Page.HOME, sideX, panelY + 58));
        addRenderableWidget(navButton("◈  X-Ray", Page.XRAY, sideX, panelY + 84));
        addRenderableWidget(Button.builder(Component.literal("☷  ESP"), b -> {
            if (minecraft != null) minecraft.setScreen(new OreVisionEspScreen(this));
        }).bounds(sideX, panelY + 110, 104, 22).build());
        addRenderableWidget(Button.builder(Component.literal("◇  Руды"), b -> {
            if (minecraft != null) minecraft.setScreen(new OreVisionOresScreen(this));
        }).bounds(sideX, panelY + 136, 104, 22).build());

        if (page == Page.HOME) {
            addRenderableWidget(toggleButton(xrayLabel(), contentX, top, 220, () -> {
                OreVisionConfig.xrayEnabled = !OreVisionConfig.xrayEnabled;
            }, this::xrayLabel));
            addRenderableWidget(toggleButton(playersLabel(), contentX, top + 34, 220, () -> {
                OreVisionConfig.playersEnabled = !OreVisionConfig.playersEnabled;
            }, this::playersLabel));
            addRenderableWidget(toggleButton(mobsLabel(), contentX, top + 68, 220, () -> {
                OreVisionConfig.mobsEnabled = !OreVisionConfig.mobsEnabled;
            }, this::mobsLabel));
            addRenderableWidget(Button.builder(Component.literal("Открыть настройки ESP  →"), b -> {
                if (minecraft != null) minecraft.setScreen(new OreVisionEspScreen(this));
            }).bounds(contentX, top + 112, 220, 22).build());
        } else {
            addRenderableWidget(toggleButton(xrayLabel(), contentX, top, 220, () -> {
                OreVisionConfig.xrayEnabled = !OreVisionConfig.xrayEnabled;
            }, this::xrayLabel));
            addRenderableWidget(Button.builder(widthLabel(), b -> {
                OreVisionConfig.outlineWidth = OreVisionConfig.outlineWidth % 5 + 1;
                OreVisionConfig.save();
                b.setMessage(widthLabel());
            }).bounds(contentX, top + 38, 220, 22).build());
            addRenderableWidget(Button.builder(Component.literal("Настроить отображение руд  →"), b -> {
                if (minecraft != null) minecraft.setScreen(new OreVisionOresScreen(this));
            }).bounds(contentX, top + 76, 220, 22).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
            .bounds(contentX, panelY + 196, 220, 22).build());
    }

    private Button navButton(String text, Page target, int x, int y) {
        return Button.builder(Component.literal((page == target ? "» " : "  ") + text), b -> {
            page = target;
            init();
        }).bounds(x, y, 104, 22).build();
    }

    private Button toggleButton(Component label, int x, int y, int w, Runnable action,
                                java.util.function.Supplier<Component> updatedLabel) {
        return Button.builder(label, b -> {
            action.run();
            OreVisionConfig.save();
            b.setMessage(updatedLabel.get());
        }).bounds(x, y, w, 24).build();
    }

    private Component state(String name, boolean enabled) {
        return Component.literal(name + "     " + (enabled ? "§a● ВКЛЮЧЕНО" : "§c● ВЫКЛЮЧЕНО"));
    }

    private Component xrayLabel() { return state("X-Ray", OreVisionConfig.xrayEnabled); }
    private Component playersLabel() { return state("ESP игроков", OreVisionConfig.playersEnabled); }
    private Component mobsLabel() { return state("ESP мобов", OreVisionConfig.mobsEnabled); }
    private Component widthLabel() { return Component.literal("Толщина контура:  " + OreVisionConfig.outlineWidth); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g, mx, my, partialTick);
        int x = Math.max(8, width / 2 - 190);
        int y = Math.max(8, height / 2 - 118);

        g.fill(x, y, x + 380, y + 236, BG);
        g.fill(x, y, x + 380, y + 3, ACCENT);
        g.fill(x + 10, y + 44, x + 370, y + 45, LINE);
        g.fill(x + 120, y + 52, x + 121, y + 222, LINE);
        g.fill(x + 10, y + 52, x + 112, y + 222, PANEL);

        g.drawString(font, Component.literal("OreVision"), x + 14, y + 13, 0xFFFFFFFF, false);
        g.drawString(font, Component.literal("CLIENT CONTROL CENTER"), x + 92, y + 16, MUTED, false);
        g.drawString(font, Component.literal(page == Page.HOME ? "ОБЗОР" : "НАСТРОЙКИ X-RAY"),
            x + 136, y + 54, ACCENT, false);

        if (page == Page.HOME) {
            g.drawString(font, Component.literal("БЫСТРОЕ УПРАВЛЕНИЕ"), x + 136, y + 72, 0xFFFFFFFF, false);
            g.drawString(font, Component.literal("Переключай функции прямо здесь."), x + 136, y + 164, MUTED, false);
        } else {
            g.drawString(font, Component.literal("КОНТУР РУД"), x + 136, y + 72, 0xFFFFFFFF, false);
            g.drawString(font, Component.literal("Настрой X-Ray и толщину обводки."), x + 136, y + 164, MUTED, false);
        }

        g.drawString(font, Component.literal("РАЗДЕЛЫ"), x + 20, y + 48, MUTED, false);
        g.drawString(font, Component.literal("NeoForge 1.21.1"), x + 14, y + 218, MUTED, false);
        super.render(g, mx, my, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}