package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionOresScreen extends Screen {
    private final Screen parent;
    private static final int[] RANGE_OPTIONS = {16, 24, 32, 40, 48};
    private static final int[] COLOR_OPTIONS = {0x26F2FF, 0x33FF40, 0xFFD21A, 0xFF7326, 0xFF2929, 0x3359FF, 0xFFFFFF, 0xD66BFF};

    public OreVisionOresScreen(Screen parent) {
        super(Component.literal("OreVision — настройки руд"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = width / 2 - 155;
        int right = width / 2 + 5;
        int top = height / 2 - 75;
        addRenderableWidget(Button.builder(rangeLabel(), b -> {
            int current = 0;
            for (int i = 0; i < RANGE_OPTIONS.length; i++) if (RANGE_OPTIONS[i] == OreVisionConfig.oreRange) current = i;
            OreVisionConfig.oreRange = RANGE_OPTIONS[(current + 1) % RANGE_OPTIONS.length];
            OreVisionConfig.save();
            b.setMessage(rangeLabel());
        }).bounds(width / 2 - 100, top - 29, 200, 20).build());

        for (int i = 0; i < OreVisionConfig.ORE_NAMES.length; i++) {
            final int index = i;
            int column = i / 5;
            int row = i % 5;
            int x = column == 0 ? left : right;
            int y = top + row * 23;
            addRenderableWidget(Button.builder(enabledLabel(index), b -> {
                OreVisionConfig.oreEnabled[index] = !OreVisionConfig.oreEnabled[index];
                OreVisionConfig.save();
                b.setMessage(enabledLabel(index));
            }).bounds(x, y, 112, 20).build());
            addRenderableWidget(Button.builder(colorLabel(index), b -> {
                int current = 0;
                for (int c = 0; c < COLOR_OPTIONS.length; c++) if (COLOR_OPTIONS[c] == OreVisionConfig.oreColors[index]) current = c;
                OreVisionConfig.oreColors[index] = COLOR_OPTIONS[(current + 1) % COLOR_OPTIONS.length];
                OreVisionConfig.save();
                b.setMessage(colorLabel(index));
            }).bounds(x + 115, y, 40, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("← Назад"), b -> {
            if (minecraft != null) minecraft.setScreen(parent);
        }).bounds(width / 2 - 100, top + 5 * 23 + 7, 200, 20).build());
    }

    private Component rangeLabel() { return Component.literal("Дальность руды: " + OreVisionConfig.oreRange + " блоков"); }
    private Component enabledLabel(int i) { return Component.literal((OreVisionConfig.oreEnabled[i] ? "§a✓ " : "§c✗ ") + OreVisionConfig.ORE_NAMES[i]); }
    private Component colorLabel(int i) { return Component.literal("■").withStyle(style -> style.withColor(OreVisionConfig.oreColors[i] & 0xFFFFFF)); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g, mx, my, partialTick);
        int panelX = width / 2 - 170;
        int panelY = height / 2 - 130;
        g.fill(panelX, panelY, panelX + 340, panelY + 290, 0xE8101725);
        g.fill(panelX, panelY, panelX + 340, panelY + 3, 0xFF39C5FF);
        g.drawCenteredString(font, title, width / 2, panelY + 12, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.literal("ВЫБЕРИ РУДЫ И ИХ ЦВЕТ"), width / 2, panelY + 29, 0xFF9CB4CC);
        g.fill(panelX + 12, panelY + 44, panelX + 328, panelY + 45, 0xFF34465F);
        super.render(g, mx, my, partialTick);
    }
    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override
    public boolean isPauseScreen() { return false; }
}