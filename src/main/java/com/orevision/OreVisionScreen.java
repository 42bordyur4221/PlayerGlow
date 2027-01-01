package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

/** Full-screen glass-style module dashboard. Existing module logic remains in the module registry. */
public class OreVisionScreen extends Screen {
    private final Screen parent;

    // Neutral graphite surfaces with the original soft violet accent.
    private static int GLASS = 0xE9161822;
    private static int CARD = 0xE9232530;
    private static int CARD_HOVER = 0xF0333542;
    private static int ACCENT = 0xFF9B8CFF;
    private static int ACCENT_DARK = 0xFF6256B8;
    private static final int WHITE = 0xFFF2F1F5;
    private static final int MUTED = 0xFFAAAAB4;
    private static final int LINE = 0xFF373947;

    private static final String[] CATEGORY_NAMES = {
        "Combat", "Movement", "Player", "Render", "Misc"
    };
    private static final String[] CATEGORY_HINTS = {
        "Боевые функции", "Передвижение", "Игроки и сущности", "Визуальные эффекты", "Инструменты и HUD"
    };

    private final int[] scroll = new int[5];
    private final boolean[] expanded = new boolean[13];
    private String search = "";
    private boolean searchFocused;
    private String draggingSpeedModule = null;
    private final Map<String, Float> hoverAnimations = new HashMap<>();
    private final Map<String, Float> animatedHeights = new HashMap<>();
    private final Map<String, Long> clickAnimations = new HashMap<>();
    private long lastAnimationFrameNanos;
    private float animationLerp = 0.0f;
    private int introTicks;
    private boolean settingsOpen;

    public OreVisionScreen(Screen parent) {
        super(Component.literal("OreVision"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /**
     * Rounded rectangle with 4x4 supersampled corner coverage.
     * Only the corner pixels need alpha blending; the center stays a fast solid fill.
     */
    private void rounded(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        OreVisionGlass.rounded(g, x, y, w, h, radius, color);
    }

    private int categoryOf(OreVisionModule module) {
        return switch (module.category()) {
            case COMBAT -> 0;
            case MOVEMENT -> 1;
            case PLAYER -> 2;
            case VISUALS, WORLD -> 3;
            case HUD, MISC -> 4;
        };
    }

    private List<OreVisionModule> modulesFor(int category) {
        List<OreVisionModule> result = new ArrayList<>();
        String needle = search.toLowerCase(Locale.ROOT);
        for (OreVisionModule module : OreVisionModuleManager.all()) {
            if (categoryOf(module) != category) continue;
            if (!needle.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(needle)
                && !module.description().toLowerCase(Locale.ROOT).contains(needle)) continue;
            result.add(module);
        }
        return result;
    }

    private int columnWidth() {
        int margin = width < 900 ? 10 : 22;
        return Math.max(112, (width - margin * 2 - 40) / 5);
    }

    private int columnX(int index) {
        int margin = width < 900 ? 10 : 22;
        return margin + index * (columnWidth() + 10);
    }

    private int contentTop() { return 82; }
    private int contentBottom() { return height - 48; }

    private int targetModuleHeight(OreVisionModule module) {
        int index = moduleIndex(module);
        return expanded[index] ? ((module.id().equals("freecam") || module.id().equals("flyhack")) ? 104 : 86) : 34;
    }

    private int moduleHeight(OreVisionModule module) {
        return Math.max(34, Math.round(animatedHeights.getOrDefault(module.id(), 34.0f)));
    }

    /** Update animation state once per rendered frame, independent of the monitor refresh rate. */
    private void updateVisualAnimations() {
        long now = System.nanoTime();
        float delta = lastAnimationFrameNanos == 0L ? 1.0f / 60.0f
            : Math.min(0.05f, Math.max(0.0f, (now - lastAnimationFrameNanos) / 1_000_000_000.0f));
        lastAnimationFrameNanos = now;
        animationLerp = 1.0f - (float)Math.exp(-delta / 0.105f);

        for (OreVisionModule module : OreVisionModuleManager.all()) {
            float current = animatedHeights.getOrDefault(module.id(), 34.0f);
            float target = targetModuleHeight(module);
            float factor = 1.0f - (float)Math.exp(-delta / 0.145f);
            current += (target - current) * factor;
            if (Math.abs(target - current) < 0.35f) current = target;
            animatedHeights.put(module.id(), current);
        }
    }

    private int moduleIndex(OreVisionModule module) {
        return switch (module.id()) {
            case "fullbright" -> 9;
            case "xray" -> 0;
            case "player_esp" -> 1;
            case "mob_esp" -> 2;
            case "tracers" -> 3;
            case "coordinates_hud" -> 4;
            case "armor_hud" -> 5;
            case "potion_hud" -> 6;
            case "freecam" -> 7;
            case "flyhack" -> 8;
            case "auto_miner" -> 10;
            case "sixth_sense" -> 11;
            case "combat" -> 12;
            default -> 6;
        };
    }

    private void drawModule(GuiGraphics g, OreVisionModule module, int x, int y, int w,
                            int mouseX, int mouseY) {
        int h = moduleHeight(module);
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        boolean enabled = module.isEnabled();
        float press = clickAmount(module.id());
        float scale = 1.0f - press * 0.055f;
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0, y + h / 2.0, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.pose().translate(-(x + w / 2.0), -(y + h / 2.0), 0);
        float hoverValue = hoverAnimations.getOrDefault(module.id(), 0.0f);
        float targetHover = OreVisionConfig.menuAnimationsEnabled && hover ? 1.0f : 0.0f;
        hoverValue += (targetHover - hoverValue) * animationLerp;
        if (Math.abs(targetHover - hoverValue) < 0.01f) hoverValue = targetHover;
        hoverAnimations.put(module.id(), hoverValue);
        int baseTint = enabled ? 0xD932303C : 0xB9232530;
        int hoverTint = enabled ? 0xE0444058 : 0xD0333542;
        float clickValue = press;
        int cardTint = mixColor(baseTint, hoverTint, hoverValue);
        cardTint = mixColor(cardTint, 0xFFB9ACFF, clickValue * 0.30f);
        rounded(g, x, y, w, h, 13, cardTint);
        OreVisionGlass.card(g, x, y, w, h, 0x12FFFFFF, enabled || hoverValue > 0.08f || clickValue > 0.05f);
        if (clickValue > 0.02f) rounded(g, x + 2, y + 2, w - 4, h - 4, 11,
            ((int)(clickValue * 38) << 24) | 0x00C9BFFF);
        if (enabled) g.fill(x + 7, y + 2, x + w - 7, y + 3, 0x665F55A8);

        String name = module.name();
        int maxName = Math.max(30, w - 72);
        if (font.width(name) > maxName) name = font.plainSubstrByWidth(name, maxName);
        g.drawString(font, Component.literal(name), x + 10, y + 7, WHITE, false);

        int switchW = 30;
        int sx = x + w - switchW - 8;
        int sy = y + 7;
        rounded(g, sx, sy, switchW, 18, 9, enabled ? ACCENT_DARK : 0xFF50515B);
        rounded(g, enabled ? sx + 16 : sx + 2, sy + 2, 14, 14, 7,
            enabled ? 0xFFE9E4FF : 0xFFB0B0C0);

        if (h > 34) {
            // Clip expanded content to the animated card bounds so it cannot spill out while collapsing.
            g.enableScissor(x + 1, y + 30, x + w - 1, y + h - 1);
            // Fade content against the full expanded height in both directions.
            float expandedRange = (module.id().equals("freecam") || module.id().equals("flyhack")) ? 70.0f : 52.0f;
            float reveal = smoothStep((h - 34.0f) / expandedRange);
            int dividerColor = withAlpha(LINE, reveal);
            int descColor = withAlpha(MUTED, reveal);
            int statusColor = withAlpha(enabled ? ACCENT : MUTED, reveal);
            int actionColor = withAlpha(ACCENT, reveal);
            g.fill(x + 9, y + 29, x + w - 9, y + 30, dividerColor);
            String desc = module.description();
            int maxDesc = Math.max(30, w - 18);
            if (font.width(desc) > maxDesc) desc = font.plainSubstrByWidth(desc, maxDesc - 4) + "…";
            g.drawString(font, Component.literal(desc), x + 10, y + 37, descColor, false);
            String hotkey = switch (module.id()) {
                case "xray" -> OreVisionHotkeys.displayName("xray");
                case "player_esp" -> OreVisionHotkeys.displayName("player_esp");
                case "freecam" -> OreVisionHotkeys.displayName("freecam");
                case "flyhack" -> OreVisionHotkeys.displayName("flyhack");
                default -> "Без клавиши";
            };
            g.drawString(font, Component.literal((enabled ? "Включён" : "Выключен") + "  •  " + hotkey),
                x + 10, y + 51, statusColor, false);
            if (module.id().equals("freecam") || module.id().equals("flyhack")) {
                double moduleSpeed = module.id().equals("freecam") ? OreVisionConfig.freecamSpeed : OreVisionConfig.flyHackSpeed;
                String speed = String.format(Locale.ROOT, "Скорость: %.2f  •  Ctrl: ×3", moduleSpeed);
                g.drawString(font, Component.literal(speed), x + 10, y + 68, actionColor, false);
                int sliderX = x + 10, sliderY = y + 88, sliderW = w - 20;
                double minSpeed = module.id().equals("freecam") ? 0.25 : 0.2;
                double progress = (moduleSpeed - minSpeed) / (3.0 - minSpeed);
                rounded(g, sliderX, sliderY, sliderW, 6, 3, withAlpha(0xFF484956, reveal));
                rounded(g, sliderX, sliderY, Math.max(6, (int)(sliderW * progress)), 6, 3, withAlpha(ACCENT_DARK, reveal));
                int knobX = sliderX + (int)((sliderW - 8) * progress);
                rounded(g, knobX, sliderY - 3, 8, 12, 4, withAlpha(0xFFE9E4FF, reveal));
            } else if (hasSettings(module)) {
                String action = "НАСТРОИТЬ  →";
                g.drawString(font, Component.literal(action), x + 10, y + 68, actionColor, false);
            } else {
                g.drawString(font, Component.literal("Нажми переключатель, чтобы включить"),
                    x + 10, y + 68, descColor, false);
            }
            g.disableScissor();
        }
        g.pose().popPose();
    }

    private boolean hasSettings(OreVisionModule module) {
        return module.id().equals("combat") || module.id().equals("xray") || module.id().equals("player_esp")
            || module.id().equals("mob_esp") || module.id().endsWith("_hud") || module.id().equals("freecam") || module.id().equals("flyhack");
    }

    @Override
    public void tick() {
        super.tick();
        if (introTicks < 12) introTicks++;
        if (!OreVisionConfig.menuAnimationsEnabled) {
            clickAnimations.clear();
        } else {
            long now = System.nanoTime();
            clickAnimations.entrySet().removeIf(entry -> now - entry.getValue() >= 320_000_000L);
        }
    }

    private float clickAmount(String key) {
        if (!OreVisionConfig.menuAnimationsEnabled) return 0.0f;
        Long started = clickAnimations.get(key);
        if (started == null) return 0.0f;
        float progress = Math.min(1.0f, (System.nanoTime() - started) / 320_000_000.0f);
        // Smoothstep gives the press/release curve zero velocity at both ends.
        return 1.0f - progress * progress * (3.0f - 2.0f * progress);
    }

    private void playClick(String key) {
        if (OreVisionConfig.menuAnimationsEnabled) clickAnimations.put(key, System.nanoTime());
    }

    private static int withAlpha(int color, float opacity) {
        int alpha = (color >>> 24) & 255;
        int nextAlpha = Math.max(0, Math.min(255, Math.round(alpha * Math.max(0.0f, Math.min(1.0f, opacity)))));
        return (color & 0x00FFFFFF) | (nextAlpha << 24);
    }

    private static float smoothStep(float value) {
        float t = Math.max(0.0f, Math.min(1.0f, value));
        return t * t * (3.0f - 2.0f * t);
    }

    private static int mixColor(int from, int to, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));
        int a = (int)(((from >>> 24) & 255) + ((((to >>> 24) & 255) - ((from >>> 24) & 255)) * t));
        int r = (int)(((from >>> 16) & 255) + ((((to >>> 16) & 255) - ((from >>> 16) & 255)) * t));
        int gr = (int)(((from >>> 8) & 255) + ((((to >>> 8) & 255) - ((from >>> 8) & 255)) * t));
        int b = (int)((from & 255) + (((to & 255) - (from & 255)) * t));
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateVisualAnimations();
        // Apply the user's saved RGB theme before drawing this frame.
        GLASS = 0xE9000000 | OreVisionConfig.menuPanelColor;
        CARD = 0xE9000000 | OreVisionConfig.menuCardColor;
        CARD_HOVER = 0xF0000000 | OreVisionConfig.menuCardHoverColor;
        ACCENT = 0xFF000000 | OreVisionConfig.menuAccentColor;
        ACCENT_DARK = 0xFF000000 | OreVisionConfig.menuAccentDarkColor;
        // Avoid Minecraft post-process blur on the full-screen menu; it is expensive and unnecessary for glass UI.
        g.fill(0, 0, width, height, 0x88060812);

        // Header glass bar
        rounded(g, 14, 12, width - 28, 54, 15, (0xB9000000 | OreVisionConfig.menuPanelColor));
        OreVisionGlass.panel(g, 14, 12, width - 28, 54, 15, 0x301D1F2B);
        int introWidth = OreVisionConfig.menuAnimationsEnabled
            ? Math.max(1, (int)((width - 28) * Math.min(1.0f, introTicks / 12.0f)))
            : width - 28;
        rounded(g, 14 + (width - 28 - introWidth) / 2, 12, introWidth, 3, 2, ACCENT);
        g.drawString(font, Component.literal("OreVision"), 28, 24, WHITE, false);
        g.drawString(font, Component.literal("CLIENT  •  NEOFORGE 1.21.1"), 28, 42, MUTED, false);
        g.drawString(font, Component.literal("MODULES"), width - 118, 27, ACCENT, false);

        int searchW = Math.min(220, Math.max(120, width / 7));
        int searchX = width - searchW - 142;
        boolean searchHover = inside(mouseX, mouseY, searchX, 24, searchW, 25);
        rounded(g, searchX, 24, searchW, 25, 11, searchFocused ? 0xFF3A3B44 : (searchHover ? CARD_HOVER : CARD));
        rounded(g, searchX, 24, 3, 25, 2, searchFocused ? ACCENT : LINE);
        String searchText = search.isEmpty() ? "Поиск модулей..." : search;
        int searchColor = search.isEmpty() ? MUTED : WHITE;
        g.drawString(font, Component.literal(searchText), searchX + 9, 33, searchColor, false);
        if (searchFocused) {
            int cursorX = searchX + 9 + font.width(search);
            g.fill(cursorX, 31, cursorX + 1, 43, ACCENT);
        }

        @SuppressWarnings("unchecked")
        List<OreVisionModule>[] visibleModules = new List[5];
        for (int c = 0; c < 5; c++) visibleModules[c] = modulesFor(c);

        int activeModules = (int) OreVisionModuleManager.all().stream().filter(OreVisionModule::isEnabled).count();
        g.drawString(font, Component.literal(activeModules + " АКТИВНО"), width - 118, 43, MUTED, false);

        for (int c = 0; c < 5; c++) {
            int x = columnX(c);
            int w = columnWidth();
            int top = contentTop();
            int bottom = contentBottom();

            // Each category is its own translucent vertical panel.
            rounded(g, x + 3, top + 4, w, bottom - top, 20, 0x44000000);
            rounded(g, x, top, w, bottom - top, 20, (0xB9000000 | OreVisionConfig.menuPanelColor));
            OreVisionGlass.panel(g, x, top, w, bottom - top, 16, 0x221D2030);
            rounded(g, x + 8, top, w - 16, 3, 2, ACCENT_DARK);
            g.drawCenteredString(font, Component.literal(CATEGORY_NAMES[c]), x + w / 2, top + 12, WHITE);
            g.drawCenteredString(font, Component.literal(CATEGORY_HINTS[c]), x + w / 2, top + 27, MUTED);
            g.fill(x + 8, top + 43, x + w - 8, top + 44, LINE);
            List<OreVisionModule> modules = visibleModules[c];
            int enabledCount = (int) modules.stream().filter(OreVisionModule::isEnabled).count();
            String count = enabledCount + "/" + modules.size();
            int pillW = font.width(count) + 12;
            rounded(g, x + w - pillW - 8, top + 8, pillW, 13, 6, 0xFF393A43);
            g.drawCenteredString(font, Component.literal(count), x + w - pillW / 2 - 8, top + 11, ACCENT);

            int availableTop = top + 44;
            g.enableScissor(x + 2, availableTop, x + w - 2, bottom - 7);
            int cy = availableTop - scroll[c];
            if (modules.isEmpty()) {
                String empty = search.isEmpty() ? "Пока пусто" : "Ничего не найдено";
                g.drawCenteredString(font, Component.literal(empty), x + w / 2, availableTop + 20, MUTED);
                if (search.isEmpty()) {
                    g.drawCenteredString(font, Component.literal("Новые модули"), x + w / 2, availableTop + 34, MUTED);
                    g.drawCenteredString(font, Component.literal("появятся здесь"), x + w / 2, availableTop + 46, MUTED);
                }
            } else {
                for (OreVisionModule module : modules) {
                    drawModule(g, module, x + 7, cy, w - 14, mouseX, mouseY);
                    cy += moduleHeight(module) + 6;
                }
            }
            g.disableScissor();

            int total = modules.stream().mapToInt(m -> moduleHeight(m) + 6).sum();
            int view = bottom - availableTop - 8;
            if (total > view) {
                int trackX = x + w - 4;
                g.fill(trackX, availableTop, trackX + 2, bottom - 8, 0x553B3A50);
                int thumbH = Math.max(18, view * view / total);
                int maxScroll = total - view;
                int thumbY = availableTop + (view - thumbH) * scroll[c] / Math.max(1, maxScroll);
                g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, ACCENT);
            }
        }

        // Bottom utility strip: detailed tools are grouped in Settings.
        rounded(g, 14, height - 38, width - 28, 26, 9, (0xB9000000 | OreVisionConfig.menuPanelColor));
        OreVisionGlass.panel(g, 14, height - 38, width - 28, 26, 9, 0x221D2030);
        g.drawString(font, Component.literal("HOME  •  ОТКРЫТЬ МЕНЮ"), 26, height - 29, MUTED, false);
        drawBottomButton(g, width - 214, height - 34, 92, "Настройки", mouseX, mouseY);
        drawBottomButton(g, width - 114, height - 34, 88, "Закрыть", mouseX, mouseY);
        if (settingsOpen) drawSettingsPanel(g, mouseX, mouseY);
    }

    private void drawBottomButton(GuiGraphics g, int x, int y, int w, String label, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, 20);
        float pressed = clickAmount("button:" + label);
        float scale = 1.0f - pressed * 0.10f;
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0, y + 10.0, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.pose().translate(-(x + w / 2.0), -(y + 10.0), 0);
        rounded(g, x, y, w, 20, 10, mixColor(hover ? CARD_HOVER : CARD, 0xFFB9ACFF, pressed * 0.30f));
        if (pressed > 0.02f) rounded(g, x + 2, y + 2, w - 4, 16, 8, ((int)(pressed * 34) << 24) | 0x00C9BFFF);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + 6, WHITE);
        g.pose().popPose();
    }

    private void drawSettingsPanel(GuiGraphics g, int mouseX, int mouseY) {
        int panelW = 330, panelH = 188;
        int px = (width - panelW) / 2, py = (height - panelH) / 2;
        rounded(g, px, py, panelW, panelH, 18, 0xF0161822);
        OreVisionGlass.panel(g, px, py, panelW, panelH, 18, 0x301D1F2B);
        g.drawCenteredString(font, Component.literal("НАСТРОЙКИ"), width / 2, py + 14, WHITE);
        g.drawCenteredString(font, Component.literal("Внешний вид и управление"), width / 2, py + 29, MUTED);
        int bw = 142, bh = 28, gap = 12;
        int left = px + 17, right = left + bw + gap, row1 = py + 54, row2 = row1 + 38, row3 = row2 + 38;
        drawSettingsButton(g, left, row1, bw, bh, "RGB — Цвета", "settings:rgb", mouseX, mouseY);
        drawSettingsButton(g, right, row1, bw, bh, "HUD — Интерфейс", "settings:hud", mouseX, mouseY);
        drawSettingsButton(g, left, row2, bw, bh, "Клавиши", "settings:keys", mouseX, mouseY);
        drawSettingsButton(g, right, row2, bw, bh,
            "Анимации: " + (OreVisionConfig.menuAnimationsEnabled ? "ВКЛ" : "ВЫКЛ"),
            "settings:animations", mouseX, mouseY);
        drawSettingsButton(g, left + 77, row3, bw, bh, "Готово", "settings:done", mouseX, mouseY);
    }

    private void drawSettingsButton(GuiGraphics g, int x, int y, int w, int h, String label,
                                    String key, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        float pressed = clickAmount(key);
        float scale = 1.0f - pressed * 0.10f;
        g.pose().pushPose();
        g.pose().translate(x + w / 2.0, y + h / 2.0, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.pose().translate(-(x + w / 2.0), -(y + h / 2.0), 0);
        rounded(g, x, y, w, h, 10, mixColor(hover ? CARD_HOVER : CARD, 0xFFB9ACFF, pressed * 0.30f));
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + 10, WHITE);
        g.pose().popPose();
    }

    private void openSettings(OreVisionModule module) {
        if (minecraft == null) return;
        switch (module.id()) {
            case "combat" -> minecraft.setScreen(new OreVisionCombatScreen(this));
            case "xray" -> minecraft.setScreen(new OreVisionOresScreen(this));
            case "player_esp", "mob_esp" -> minecraft.setScreen(new OreVisionEspScreen(this));
            case "coordinates_hud", "armor_hud", "potion_hud" -> minecraft.setScreen(new OreVisionHudEditorScreen(this));
            default -> { }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int searchW = Math.min(220, Math.max(120, width / 7));
        int searchX = width - searchW - 142;
        searchFocused = inside(mouseX, mouseY, searchX, 24, searchW, 25);

        if (settingsOpen) {
            int panelW = 330, panelH = 188;
            int px = (width - panelW) / 2, py = (height - panelH) / 2;
            int bw = 142, bh = 28, gap = 12;
            int left = px + 17, right = left + bw + gap, row1 = py + 54, row2 = row1 + 38, row3 = row2 + 38;
            if (inside(mouseX, mouseY, left, row1, bw, bh)) {
                playClick("settings:rgb");
                if (minecraft != null) minecraft.setScreen(new OreVisionColorEditorScreen(this));
                return true;
            }
            if (inside(mouseX, mouseY, right, row1, bw, bh)) {
                playClick("settings:hud");
                if (minecraft != null) minecraft.setScreen(new OreVisionHudEditorScreen(this));
                return true;
            }
            if (inside(mouseX, mouseY, left, row2, bw, bh)) {
                playClick("settings:keys");
                if (minecraft != null) minecraft.setScreen(new OreVisionKeybindScreen(this));
                return true;
            }
            if (inside(mouseX, mouseY, right, row2, bw, bh)) {
                playClick("settings:animations");
                OreVisionConfig.menuAnimationsEnabled = !OreVisionConfig.menuAnimationsEnabled;
                OreVisionConfig.save();
                if (!OreVisionConfig.menuAnimationsEnabled) {
                    hoverAnimations.clear();
                    clickAnimations.clear();
                }
                return true;
            }
            if (inside(mouseX, mouseY, left + 77, row3, bw, bh)) {
                playClick("settings:done");
                settingsOpen = false;
                return true;
            }
            return true;
        }
        if (inside(mouseX, mouseY, width - 214, height - 34, 92, 20)) {
            playClick("button:Настройки");
            settingsOpen = true;
            return true;
        }
        if (inside(mouseX, mouseY, width - 114, height - 34, 88, 20)) {
            playClick("button:Закрыть");
            onClose();
            return true;
        }

        for (int c = 0; c < 5; c++) {
            int x = columnX(c);
            int w = columnWidth();
            int top = contentTop() + 51;
            int bottom = contentBottom() - 7;
            if (!inside(mouseX, mouseY, x, top, w, bottom - top)) continue;

            int cy = top - scroll[c];
            for (OreVisionModule module : modulesFor(c)) {
                int h = moduleHeight(module);
                if (inside(mouseX, mouseY, x + 7, cy, w - 14, h)) {
                    playClick(module.id());
                    if ((module.id().equals("freecam") || module.id().equals("flyhack")) && h > 34 && mouseY >= cy + 78 && mouseY <= cy + 101) {
                        draggingSpeedModule = module.id();
                        updateSpeedFromMouse(module.id(), mouseX, x + 7, w - 14);
                    } else if (h > 34 && mouseY >= cy + 62 && hasSettings(module)
                        && !module.id().equals("freecam") && !module.id().equals("flyhack")) {
                        openSettings(module);
                    } else if (mouseX >= x + w - 48 && mouseY < cy + 28) {
                        module.toggle();
                        OreVisionProfileManager.saveCurrent("custom");
                    } else if (mouseY < cy + 34) {
                        int idx = moduleIndex(module);
                        expanded[idx] = !expanded[idx];
                    } else if (hasSettings(module)) {
                        openSettings(module);
                    }
                    return true;
                }
                cy += h + 6;
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateSpeedFromMouse(String moduleId, double mouseX, int cardX, int cardW) {
        int sliderX = cardX + 17;
        int sliderW = cardW - 34;
        double progress = Math.max(0.0, Math.min(1.0, (mouseX - sliderX) / Math.max(1.0, sliderW)));
        if (moduleId.equals("freecam")) {
            OreVisionConfig.freecamSpeed = OreVisionConfig.clampFreecamSpeed(0.25 + progress * 2.75);
        } else if (moduleId.equals("flyhack")) {
            OreVisionConfig.flyHackSpeed = OreVisionConfig.clampFlyHackSpeed(0.2 + progress * 2.8);
        }
        OreVisionConfig.save();
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingSpeedModule != null) {
            for (int c = 0; c < 5; c++) {
                int x = columnX(c), w = columnWidth();
                for (OreVisionModule module : modulesFor(c)) {
                    if (module.id().equals(draggingSpeedModule)) {
                        updateSpeedFromMouse(module.id(), mouseX, x + 7, w - 14);
                        return true;
                    }
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingSpeedModule = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (int c = 0; c < 5; c++) {
            int x = columnX(c);
            if (!inside(mouseX, mouseY, x, contentTop(), columnWidth(), contentBottom() - contentTop())) continue;
            int total = modulesFor(c).stream().mapToInt(m -> moduleHeight(m) + 6).sum();
            int view = contentBottom() - 7 - (contentTop() + 51);
            int max = Math.max(0, total - view);
            scroll[c] = Math.max(0, Math.min(max, scroll[c] - (int) (scrollY * 24)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchFocused && !Character.isISOControl(codePoint)) {
            search += codePoint;
            for (int i = 0; i < scroll.length; i++) scroll[i] = 0;
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (searchFocused) {
                searchFocused = false;
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}