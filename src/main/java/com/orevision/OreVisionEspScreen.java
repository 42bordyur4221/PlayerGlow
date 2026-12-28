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
        super(Component.literal("OreVision — ESP 3.0"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = Math.max(8, height / 2 - 110);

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
        }).bounds(x, y + 23, 200, 20).build());

        addRenderableWidget(Button.builder(distanceLabel(), b -> {
            OreVisionConfig.espShowDistance = !OreVisionConfig.espShowDistance;
            OreVisionConfig.save();
            b.setMessage(distanceLabel());
        }).bounds(x, y + 46, 200, 20).build());

        addRenderableWidget(Button.builder(playerColorLabel(), b -> {
            OreVisionConfig.playerEspColor = nextColor(OreVisionConfig.playerEspColor);
            OreVisionConfig.save();
            b.setMessage(playerColorLabel());
        }).bounds(x, y + 69, 200, 20).build());

        addCategoryRow(x, y + 94, passiveToggleLabel(), passiveColorLabel(),
            () -> OreVisionConfig.passiveMobsEspEnabled = !OreVisionConfig.passiveMobsEspEnabled,
            color -> OreVisionConfig.passiveMobsEspColor = color,
            () -> OreVisionConfig.passiveMobsEspEnabled,
            () -> OreVisionConfig.passiveMobsEspColor);

        addCategoryRow(x, y + 119, neutralToggleLabel(), neutralColorLabel(),
            () -> OreVisionConfig.neutralMobsEspEnabled = !OreVisionConfig.neutralMobsEspEnabled,
            color -> OreVisionConfig.neutralMobsEspColor = color,
            () -> OreVisionConfig.neutralMobsEspEnabled,
            () -> OreVisionConfig.neutralMobsEspColor);

        addCategoryRow(x, y + 144, hostileToggleLabel(), hostileColorLabel(),
            () -> OreVisionConfig.hostileMobsEspEnabled = !OreVisionConfig.hostileMobsEspEnabled,
            color -> OreVisionConfig.hostileMobsEspColor = color,
            () -> OreVisionConfig.hostileMobsEspEnabled,
            () -> OreVisionConfig.hostileMobsEspColor);

        addRenderableWidget(Button.builder(Component.literal("← Назад"), b -> {
            if (minecraft != null) minecraft.setScreen(parent);
        }).bounds(x, y + 174, 200, 20).build());
    }

    private void addCategoryRow(int x, int y, Component toggleLabel, Component colorLabel,
                                Runnable toggle, java.util.function.IntConsumer setColor,
                                java.util.function.BooleanSupplier enabled,
                                java.util.function.IntSupplier currentColor) {
        addRenderableWidget(Button.builder(toggleLabel, b -> {
            toggle.run();
            OreVisionConfig.save();
            b.setMessage(categoryToggleLabel(toggleLabel.getString().split(":")[0], enabled.getAsBoolean()));
        }).bounds(x, y, 105, 20).build());

        addRenderableWidget(Button.builder(colorLabel, b -> {
            setColor.accept(nextColor(currentColor.getAsInt()));
            OreVisionConfig.save();
            b.setMessage(categoryColorLabel(colorLabel.getString().split(":")[0], currentColor.getAsInt()));
        }).bounds(x + 110, y, 90, 20).build());
    }

    private Component categoryToggleLabel(String name, boolean enabled) {
        return Component.literal(name + ": " + (enabled ? "§aВКЛ" : "§cВЫКЛ"));
    }

    private Component categoryColorLabel(String name, int color) {
        return Component.literal("■ " + name).withStyle(style -> style.withColor(color & 0xFFFFFF));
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
        return categoryColorLabel("Игроки", OreVisionConfig.playerEspColor);
    }

    private Component passiveToggleLabel() {
        return categoryToggleLabel("Мирные", OreVisionConfig.passiveMobsEspEnabled);
    }

    private Component neutralToggleLabel() {
        return categoryToggleLabel("Нейтральные", OreVisionConfig.neutralMobsEspEnabled);
    }

    private Component hostileToggleLabel() {
        return categoryToggleLabel("Враждебные", OreVisionConfig.hostileMobsEspEnabled);
    }

    private Component passiveColorLabel() {
        return categoryColorLabel("Мирные", OreVisionConfig.passiveMobsEspColor);
    }

    private Component neutralColorLabel() {
        return categoryColorLabel("Нейтральные", OreVisionConfig.neutralMobsEspColor);
    }

    private Component hostileColorLabel() {
        return categoryColorLabel("Враги", OreVisionConfig.hostileMobsEspColor);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g, mx, my, partialTick);
        int panelX = width / 2 - 130;
        int panelY = Math.max(0, height / 2 - 145);
        g.fill(panelX, panelY, panelX + 260, panelY + 355, 0xE8101725);
        g.fill(panelX, panelY, panelX + 260, panelY + 3, 0xFF39C5FF);
        g.drawCenteredString(font, title, width / 2, panelY + 12, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.literal("ИГРОКИ И КАТЕГОРИИ МОБОВ"), width / 2, panelY + 29, 0xFF9CB4CC);
        g.fill(panelX + 12, panelY + 44, panelX + 248, panelY + 45, 0xFF34465F);
        super.render(g, mx, my, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}