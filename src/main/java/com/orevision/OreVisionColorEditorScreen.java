package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class OreVisionColorEditorScreen extends Screen {
    private static final String[] TARGETS = {
        "Игроки", "Мобы: мирные", "Мобы: нейтральные", "Мобы: враждебные",
        "Алмаз", "Изумруд", "Золото", "Железо", "Медь", "Редстоун",
        "Лазурит", "Уголь", "Кварц", "Древние обломки",
        "Меню: акцент", "Меню: тёмный акцент", "Меню: панели", "Меню: карточки", "Меню: наведение"
    };
    private static final int PANEL = 0xFF1B1D25;
    private static final int CARD = 0xFF292C35;
    private static final int ACCENT = 0xFF9B8CFF;
    private static final int WHITE = 0xFFF2F1F5;
    private static final int MUTED = 0xFFAAAAB4;

    private final Screen parent;
    private int selected;
    private int listScroll;
    private int red, green, blue;
    private int draggingChannel = -1;

    public OreVisionColorEditorScreen(Screen parent) {
        super(Component.literal("OreVision — RGB Editor"));
        this.parent = parent;
    }

    @Override protected void init() {
        loadSelectedColor();
    }

    private int getColor(int index) {
        if (index == 0) return OreVisionConfig.playerEspColor;
        if (index == 1) return OreVisionConfig.passiveMobsEspColor;
        if (index == 2) return OreVisionConfig.neutralMobsEspColor;
        if (index == 3) return OreVisionConfig.hostileMobsEspColor;
        if (index < 14) return OreVisionConfig.oreColors[index - 4];
        return switch (index) {
            case 14 -> OreVisionConfig.menuAccentColor;
            case 15 -> OreVisionConfig.menuAccentDarkColor;
            case 16 -> OreVisionConfig.menuPanelColor;
            case 17 -> OreVisionConfig.menuCardColor;
            default -> OreVisionConfig.menuCardHoverColor;
        };
    }

    private void setColor(int index, int color) {
        color &= 0xFFFFFF;
        if (index == 0) OreVisionConfig.playerEspColor = color;
        else if (index == 1) OreVisionConfig.passiveMobsEspColor = color;
        else if (index == 2) OreVisionConfig.neutralMobsEspColor = color;
        else if (index == 3) OreVisionConfig.hostileMobsEspColor = color;
        else if (index < 14) OreVisionConfig.oreColors[index - 4] = color;
        else switch (index) {
            case 14 -> OreVisionConfig.menuAccentColor = color;
            case 15 -> OreVisionConfig.menuAccentDarkColor = color;
            case 16 -> OreVisionConfig.menuPanelColor = color;
            case 17 -> OreVisionConfig.menuCardColor = color;
            default -> OreVisionConfig.menuCardHoverColor = color;
        }
        OreVisionConfig.save();
    }

    private int defaultColor(int index) {
        if (index == 0) return 0xFF4040;
        if (index == 1) return 0x45E879;
        if (index == 2) return 0xFFD83D;
        if (index == 3) return 0xFF4040;
        if (index < 14) return OreVisionConfig.DEFAULT_ORE_COLORS[index - 4];
        return switch (index) {
            case 14 -> 0x9B8CFF;
            case 15 -> 0x6256B8;
            case 16 -> 0x161822;
            case 17 -> 0x232530;
            default -> 0x333542;
        };
    }

    private void loadSelectedColor() {
        int color = getColor(selected);
        red = (color >> 16) & 255;
        green = (color >> 8) & 255;
        blue = color & 255;
    }

    private int editedColor() {
        return (red << 16) | (green << 8) | blue;
    }

    private int sectionOffset(int index) {
        return index < 4 ? 0 : index < 14 ? 18 : 36;
    }

    private int rowY(int index, int y) {
        return y + 72 + index * 25 + sectionOffset(index) - listScroll;
    }

    private int maxListScroll() {
        return Math.max(0, 72 + TARGETS.length * 25 + 36 - 266);
    }

    private void drawSlider(GuiGraphics g, int x, int y, int w, String label, int value, int color) {
        g.drawString(font, Component.literal(label), x, y - 10, color, false);
        g.drawString(font, Component.literal(Integer.toString(value)), x + w - 24, y - 10, WHITE, false);
        OreVisionGlass.rounded(g, x, y, w, 6, 3, 0xFF41434D);
        int filled = (int)((w - 6) * (value / 255.0));
        OreVisionGlass.rounded(g, x, y, Math.max(6, filled + 3), 6, 3, color);
        int knobX = x + filled;
        OreVisionGlass.rounded(g, knobX - 2, y - 3, 10, 12, 6, WHITE);
    }

    private void updateSlider(double mouseX, int channel) {
        int x = width / 2 + 2;
        int w = 208;
        int value = (int)Math.round(Math.max(0, Math.min(1, (mouseX - x) / w)) * 255);
        if (channel == 0) red = value;
        else if (channel == 1) green = value;
        else blue = value;
    }

    private void apply() {
        setColor(selected, editedColor());
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        // Keep the editor crisp: do not run the global blurred-background post effect.
        g.fill(0, 0, width, height, 0xD9060812);
        int x = width / 2 - 220, y = height / 2 - 145;
        g.fill(x + 4, y + 5, x + 444, y + 295, 0x55000000);
        g.fill(x, y, x + 440, y + 290, 0xC9161822);
        OreVisionGlass.panel(g, x, y, 440, 290, 18, 0x261D2030);
        g.fill(x, y, x + 440, y + 3, ACCENT);
        g.drawString(font, Component.literal("OreVision  /  ОБЩИЙ RGB-РЕДАКТОР"), x + 16, y + 14, WHITE, false);
        g.drawString(font, Component.literal("Один редактор для ESP и всех руд"), x + 16, y + 31, MUTED, false);

        g.drawString(font, Component.literal("ЦВЕТОВЫЕ ПРОФИЛИ"), x + 16, y + 54, ACCENT, false);
        g.enableScissor(x + 12, y + 70, x + 194, y + 266);
        for (int i = 0; i < TARGETS.length; i++) {
            int rowY = rowY(i, y);
            if (i == 0 || i == 4 || i == 14) {
                String section = i == 0 ? "ESP" : i == 4 ? "X-RAY" : "МЕНЮ";
                int headerY = rowY - 16;
                if (headerY >= y + 70 && headerY <= y + 250)
                    g.drawString(font, Component.literal(section), x + 18, headerY, ACCENT, false);
            }
            if (rowY < y + 46 || rowY > y + 266) continue;
            OreVisionGlass.card(g, x + 14, rowY, 176, 22, selected == i ? 0xFF383448 : CARD, selected == i);
            OreVisionGlass.rounded(g, x + 18, rowY + 3, 16, 16, 8, 0xFF000000 | getColor(i));
            g.drawString(font, Component.literal(TARGETS[i]), x + 39, rowY + 7,
                selected == i ? ACCENT : WHITE, false);
        }
        g.disableScissor();

        g.drawString(font, Component.literal("НАСТРОЙКА ЦВЕТА"), x + 212, y + 54, ACCENT, false);
        g.drawString(font, Component.literal(TARGETS[selected]), x + 212, y + 76, WHITE, false);
        drawSlider(g, x + 212, y + 111, 208, "R", red, 0xFFFF7777);
        drawSlider(g, x + 212, y + 139, 208, "G", green, 0xFF72E69A);
        drawSlider(g, x + 212, y + 167, 208, "B", blue, 0xFF79A9FF);

        int preview = 0xFF000000 | editedColor();
        OreVisionGlass.rounded(g, x + 212, y + 185, 208, 20, 8, preview);
        g.drawString(font, Component.literal(String.format("#%06X", editedColor())), x + 212, y + 207, MUTED, false);

        button(g, x + 212, y + 215, 96, "Применить", mx, my, ACCENT);
        button(g, x + 316, y + 215, 104, "Сбросить", mx, my, 0xFF686078);
        button(g, x + 316, y + 252, 104, "Назад", mx, my, 0xFF50515B);
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, int mx, int my, int color) {
        OreVisionGlass.button(g, x, y, w, 25, mx >= x && mx <= x + w && my >= y && my <= y + 25, color);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + 9, WHITE);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int sx = width / 2 + 2, sy = height / 2 - 34;
        if (mx >= sx - 4 && mx <= sx + 212) {
            if (my >= sy - 4 && my <= sy + 10) { draggingChannel = 0; updateSlider(mx, 0); return true; }
            if (my >= sy + 24 && my <= sy + 38) { draggingChannel = 1; updateSlider(mx, 1); return true; }
            if (my >= sy + 52 && my <= sy + 66) { draggingChannel = 2; updateSlider(mx, 2); return true; }
        }
        int x = width / 2 - 220, y = height / 2 - 145;
        if (mx >= x + 14 && mx <= x + 190 && my >= y + 70 && my <= y + 266) {
            for (int index = 0; index < TARGETS.length; index++) {
                int rowY = rowY(index, y);
                if (my >= rowY && my <= rowY + 22) {
                    selected = index;
                    loadSelectedColor();
                    return true;
                }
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

    @Override public boolean mouseDragged(double mx, double my, int button, double dragX, double dragY) {
        if (button == 0 && draggingChannel >= 0) {
            updateSlider(mx, draggingChannel);
            return true;
        }
        return super.mouseDragged(mx, my, button, dragX, dragY);
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) draggingChannel = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int x = width / 2 - 220, y = height / 2 - 145;
        if (mx >= x + 12 && mx <= x + 194 && my >= y + 70 && my <= y + 266) {
            listScroll = Math.max(0, Math.min(maxListScroll(), listScroll - (int)(sy * 25)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
