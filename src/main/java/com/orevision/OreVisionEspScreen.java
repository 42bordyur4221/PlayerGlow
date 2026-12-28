package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionEspScreen extends Screen {
    private final Screen parent;
    private static final int[] RANGE_OPTIONS = {16, 32, 48, 64, 80, 96};
    private static final int[] COLOR_OPTIONS = {
        0xFF4040, 0xFF9A32, 0xFFD83D, 0x45E879,
        0x35D9FF, 0x5577FF, 0xB060FF, 0xFFFFFF
    };

    public OreVisionEspScreen(Screen parent) {
        super(Component.literal("OreVision — ESP 2.0"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 65;

        addRenderableWidget(Button.builder(rangeLabel(), b -> {
            int current = 0;
            for (int i = 0; i < RANGE_OPTIONS.length; i++) {
                if (RANGE_OPTIONS[i] == OreVisionConfig.espRange) current = i;
            }
            OreVisionConfig.espRange = RANGE_OPTIONS[(current + 1) % RANGE_OPTIONS.length];
            OreVisionConfig.save();
            b.setMessage(rangeLabel());
        }).bounds(x, y, 200, 20).build());

        addRenderableWidget(Button.builder(namesLabel(), b -> {
            OreVisionConfig.espShowNames = !OreVisionConfig.espShowNames;
            OreVisionConfig.save();
            b.setMessage(namesLabel());
        }).bounds(x, y + 25, 200, 20).build());

        addRenderableWidget(Button.builder(distanceLabel(), b -> {
            OreVisionConfig.espShowDistance = !OreVisionConfig.espShowDistance;
            OreVisionConfig.save();
            b.setMessage(distanceLabel());
        }).bounds(x, y + 50, 200, 20).build());

        addRenderableWidget(Button.builder(playerColorLabel(), b -> {
            OreVisionConfig.playerEspColor = nextColor(OreVisionConfig.playerEspColor);
            OreVisionConfig.save();
            b.setMessage(playerColorLabel());
        }).bounds(x, y + 75, 200, 20).build());

        addRenderableWidget(Button.builder(mobColorLabel(), b -> {
            OreVisionConfig.mobEspColor = nextColor(OreVisionConfig.mobEspColor);
            OreVisionConfig.save();
            b.setMessage(mobColorLabel());
        }).bounds(x, y + 100, 200, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> {
            if (minecraft != null) minecraft.setScreen(parent);
        }).bounds(x, y + 130, 200, 20).build());
    }

    private int nextColor(int currentColor) {
        for (int i = 0; i < COLOR_OPTIONS.length; i++) {
            if (COLOR_OPTIONS[i] == currentColor) return COLOR_OPTIONS[(i + 1) % COLOR_OPTIONS.length];
        }
        return COLOR_OPTIONS[0];
    }

    private Component rangeLabel() {
        return Component.literal("Дальность ESP: " + OreVisionConfig.espRange + " блоков");
    }

    private Component namesLabel() {
        return Component.literal("Имена: " + (OreVisionConfig.espShowNames ? "§aВКЛ" : "§cВЫКЛ"));
    }

    private Component distanceLabel() {
        return Component.literal("Расстояние: " + (OreVisionConfig.espShowDistance ? "§aВКЛ" : "§cВЫКЛ"));
    }

    private Component playerColorLabel() {
        return Component.literal("■ Игроки").withStyle(style -> style.withColor(OreVisionConfig.playerEspColor & 0xFFFFFF));
    }

    private Component mobColorLabel() {
        return Component.literal("■ Мобы").withStyle(style -> style.withColor(OreVisionConfig.mobEspColor & 0xFFFFFF));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g, mx, my, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 95, 0xFFFFFF);
        super.render(g, mx, my, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
