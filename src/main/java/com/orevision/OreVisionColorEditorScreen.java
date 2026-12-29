package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionColorEditorScreen extends Screen {
    private static final String[] TARGETS = {
        "Игроки", "Мобы: мирные", "Мобы: нейтральные", "Мобы: враждебные",
        "Алмаз", "Изумруд", "Золото", "Железо", "Медь", "Редстоун",
        "Лазурит", "Уголь", "Кварц", "Древние обломки"
    };
    private static final int PANEL = 0xFF1B1D25;
    private static final int CARD = 0xFF292C35;
    private static final int ACCENT = 0xFF9B8CFF;
    private static final int WHITE = 0xFFF2F1F5;
    private static final int MUTED = 0xFFAAAAB4;

    private final Screen parent;
    private int selected;
    private int listScroll;
    private EditBox red, green, blue;

    public OreVisionColorEditorScreen(Screen parent) {
        super(Component.literal("OreVision — RGB Editor"));
        this.parent = parent;
    }

    @Override protected void init() {
        int x = width / 2 + 18;
        int y = height / 2 - 37;
        red = channelBox(x, y, "R");
        green = channelBox(x + 76, y, "G");
        blue = channelBox(x + 152, y, "B");
        addRenderableWidget(red);
        addRenderableWidget(green);
        addRenderableWidget(blue);
        setInitialFocus(red);
        loadSelectedColor();
    }

    private EditBox channelBox(int x, int y, String label) {
        EditBox box = new EditBox(font, x, y, 64, 22, Component.literal(label));
        box.setMaxLength(3);
        box.setBordered(true);
        box.setTextColor(0xFFF2F1F5);
        box.setTextColorUneditable(0xFFAAAAB4);
        box.setFilter(v -> v.isEmpty() || v.matches("\\d{1,3}"));
        return box;
    }

    private int getColor(int index) {
        if (index == 0) return OreVisionConfig.playerEspColor;
        if (index == 1) return OreVisionConfig.passiveMobsEspColor;
        if (index == 2) return OreVisionConfig.neutralMobsEspColor;
        if (index == 3) return OreVisionConfig.hostileMobsEspColor;
        return OreVisionConfig.oreColors[index - 4];
    }

    private void setColor(int index, int color) {
        color &= 0xFFFFFF;
        if (index == 0) OreVisionConfig.playerEspColor = color;
        else if (index == 1) OreVisionConfig.passiveMobsEspColor = color;
        else if (index == 2) OreVisionConfig.neutralMobsEspColor = color;
        else if (index == 3) OreVisionConfig.hostileMobsEspColor = color;
        else OreVisionConfig.oreColors[index - 4] = color;
        OreVisionConfig.save();
    }

    private int defaultColor(int index) {
        if (index == 0) return 0xFF4040;
        if (index == 1) return 0x45E879;
        if (index == 2) return 0xFFD83D;
        if (index == 3) return 0xFF4040;
        return OreVisionConfig.DEFAULT_ORE_COLORS[index - 4];
    }

    private void loadSelectedColor() {
        int color = getColor(selected);
        red.setValue(Integer.toString((color >> 16) & 255));
        green.setValue(Integer.toString((color >> 8) & 255));
        blue.setValue(Integer.toString(color & 255));
    }

    private int channel(EditBox box) {
        try { return Math.max(0, Math.min(255, Integer.parseInt(box.getValue()))); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private int editedColor() {
        return (channel(red) << 16) | (channel(green) << 8) | channel(blue);
    }

    private void apply() {
        setColor(selected, editedColor());
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Keep the editor crisp: do not run the global blurred-background post effect.
        g.fill(0, 0, width, height, 0xD9060812);
        int x = width / 2 - 220, y = height / 2 - 145;
        g.fill(x + 4, y + 5, x + 444, y + 295, 0x55000000);
        g.fill(x, y, x + 440, y + 290, PANEL);
        g.fill(x, y, x + 440, y + 3, ACCENT);
        g.drawString(font, Component.literal("OreVision  /  ОБЩИЙ RGB-РЕДАКТОР"), x + 16, y + 14, WHITE, false);
        g.drawString(font, Component.literal("Один редактор для ESP и всех руд"), x + 16, y + 31, MUTED, false);

        g.drawString(font, Component.literal("ЦВЕТОВЫЕ ПРОФИЛИ"), x + 16, y + 54, ACCENT, false);
        g.enableScissor(x + 12, y + 70, x + 194, y + 266);
        for (int i = 0; i < TARGETS.length; i++) {
            int rowY = y + 72 + i * 25 - listScroll;
            if (rowY < y + 46 || rowY > y + 266) continue;
            g.fill(x + 14, rowY, x + 190, rowY + 22, selected == i ? 0xFF383448 : CARD);
            g.fill(x + 18, rowY + 5, x + 32, rowY + 19, 0xFF000000 | getColor(i));
            g.drawString(font, Component.literal(TARGETS[i]), x + 39, rowY + 7,
                selected == i ? ACCENT : WHITE, false);
        }
        g.disableScissor();

        g.drawString(font, Component.literal("НАСТРОЙКА ЦВЕТА"), x + 212, y + 54, ACCENT, false);
        g.drawString(font, Component.literal(TARGETS[selected]), x + 212, y + 76, WHITE, false);
        g.drawString(font, Component.literal("R"), x + 240, y + 96, 0xFFFF7777, false);
        g.drawString(font, Component.literal("G"), x + 316, y + 96, 0xFF72E69A, false);
        g.drawString(font, Component.literal("B"), x + 392, y + 96, 0xFF79A9FF, false);

        super.render(g, mx, my, partialTick);
        int preview = 0xFF000000 | editedColor();
        g.fill(x + 212, y + 132, x + 420, y + 166, preview);
        g.drawString(font, Component.literal(String.format("#%06X", editedColor())), x + 212, y + 174, MUTED, false);

        button(g, x + 212, y + 215, 96, "Применить", mx, my, ACCENT);
        button(g, x + 316, y + 215, 104, "Сбросить", mx, my, 0xFF686078);
        button(g, x + 316, y + 252, 104, "Назад", mx, my, 0xFF50515B);
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, int mx, int my, int color) {
        g.fill(x, y, x + w, y + 25, mx >= x && mx <= x + w && my >= y && my <= y + 25 ? color : CARD);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + 9, WHITE);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = width / 2 - 220, y = height / 2 - 145;
        if (mx >= x + 14 && mx <= x + 190 && my >= y + 70 && my <= y + 266) {
            int index = (int)((my - (y + 72) + listScroll) / 25);
            if (index >= 0 && index < TARGETS.length) {
                selected = index;
                loadSelectedColor();
                return true;
            }
        }
        if (mx >= x + 212 && mx <= x + 308 && my >= y + 215 && my <= y + 240) {
            apply();
            return true;
        }
        if (mx >= x + 316 && mx <= x + 420 && my >= y + 215 && my <= y + 240) {
            setColor(selected, defaultColor(selected));
            loadSelectedColor();
            return true;
        }
        if (mx >= x + 316 && mx <= x + 420 && my >= y + 252 && my <= y + 277) {
            if (minecraft != null) minecraft.setScreen(parent);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int x = width / 2 - 220, y = height / 2 - 145;
        if (mx >= x + 12 && mx <= x + 194 && my >= y + 70 && my <= y + 266) {
            listScroll = Math.max(0, Math.min((TARGETS.length * 25) - 194, listScroll - (int)(sy * 25)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
