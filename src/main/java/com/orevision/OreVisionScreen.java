package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionScreen extends Screen {
    private final Screen parent;
    public OreVisionScreen(Screen parent) { super(Component.literal("OreVision")); this.parent = parent; }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 82;
        addRenderableWidget(Button.builder(xrayLabel(), b -> {
            OreVisionConfig.xrayEnabled = !OreVisionConfig.xrayEnabled;
            OreVisionConfig.save(); b.setMessage(xrayLabel());
        }).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(playersLabel(), b -> {
            OreVisionConfig.playersEnabled = !OreVisionConfig.playersEnabled;
            OreVisionConfig.save(); b.setMessage(playersLabel());
        }).bounds(x, y + 25, 200, 20).build());
        addRenderableWidget(Button.builder(mobsLabel(), b -> {
            OreVisionConfig.mobsEnabled = !OreVisionConfig.mobsEnabled;
            OreVisionConfig.save(); b.setMessage(mobsLabel());
        }).bounds(x, y + 50, 200, 20).build());
        addRenderableWidget(Button.builder(widthLabel(), b -> {
            OreVisionConfig.outlineWidth = OreVisionConfig.outlineWidth % 5 + 1;
            OreVisionConfig.save(); b.setMessage(widthLabel());
        }).bounds(x, y + 75, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Настройки ESP 2.0..."), b -> {
            if (minecraft != null) minecraft.setScreen(new OreVisionEspScreen(this));
        }).bounds(x, y + 100, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Настройки руд..."), b -> {
            if (minecraft != null) minecraft.setScreen(new OreVisionOresScreen(this));
        }).bounds(x, y + 125, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(x, y + 155, 200, 20).build());
    }
    private Component xrayLabel() { return Component.literal("X-Ray (Mouse 5): " + (OreVisionConfig.xrayEnabled ? "ON" : "OFF")); }
    private Component playersLabel() { return Component.literal("ESP игроков (Mouse 4): " + (OreVisionConfig.playersEnabled ? "ON" : "OFF")); }
    private Component mobsLabel() { return Component.literal("ESP мобов: " + (OreVisionConfig.mobsEnabled ? "ON" : "OFF")); }
    private Component widthLabel() { return Component.literal("Толщина контура: " + OreVisionConfig.outlineWidth); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g, mx, my, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 110, 0xFFFFFF);
        super.render(g, mx, my, partialTick);
    }
    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override
    public boolean isPauseScreen() { return false; }
}