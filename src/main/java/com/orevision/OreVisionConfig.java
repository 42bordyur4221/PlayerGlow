package com.orevision;

import net.neoforged.fml.loading.FMLPaths;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class OreVisionConfig {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("orevision.properties");
    public static boolean xrayEnabled = false;
    public static boolean playersEnabled = false;
    public static boolean mobsEnabled = false;
    public static boolean tracersEnabled = false;
    public static boolean coordinatesHudEnabled = false;
    public static boolean armorHudEnabled = false;
    public static boolean potionHudEnabled = false;
    public static int outlineWidth = 2;
    public static int oreRange = 32;
    public static int espRange = 48;
    public static boolean espShowNames = true;
    public static boolean espShowDistance = true;
    public static int playerEspColor = 0xFF4040;
    public static int mobEspColor = 0xB060FF;
    public static boolean passiveMobsEspEnabled = true;
    public static boolean neutralMobsEspEnabled = true;
    public static boolean hostileMobsEspEnabled = true;
    public static int passiveMobsEspColor = 0x45E879;
    public static int neutralMobsEspColor = 0xFFD83D;
    public static int hostileMobsEspColor = 0xFF4040;
    public static final String[] ORE_NAMES = {"Алмаз", "Изумруд", "Золото", "Железо", "Медь", "Редстоун", "Лазурит", "Уголь", "Кварц", "Древние обломки"};
    public static final String[] ORE_KEYS = {"diamond", "emerald", "gold", "iron", "copper", "redstone", "lapis", "coal", "quartz", "ancient_debris"};
    public static final int[] DEFAULT_ORE_COLORS = {0x26F2FF, 0x33FF40, 0xFFD21A, 0xD9D9D9, 0xFF7326, 0xFF2929, 0x3359FF, 0x666666, 0xFFFFFF, 0xA64026};
    public static final boolean[] oreEnabled = new boolean[ORE_NAMES.length];
    public static final int[] oreColors = new int[ORE_NAMES.length];
    private OreVisionConfig() {
        java.util.Arrays.fill(oreEnabled, true);
        System.arraycopy(DEFAULT_ORE_COLORS, 0, oreColors, 0, DEFAULT_ORE_COLORS.length);
    }
    static {
        java.util.Arrays.fill(oreEnabled, true);
        System.arraycopy(DEFAULT_ORE_COLORS, 0, oreColors, 0, DEFAULT_ORE_COLORS.length);
    }
    public static void load() {
        if (!Files.exists(FILE)) { save(); return; }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            p.load(reader);
            xrayEnabled = Boolean.parseBoolean(p.getProperty("xray.enabled", "false"));
            playersEnabled = Boolean.parseBoolean(p.getProperty("players.enabled", "false"));
            mobsEnabled = Boolean.parseBoolean(p.getProperty("mobs.enabled", "false"));
            tracersEnabled = Boolean.parseBoolean(p.getProperty("tracers.enabled", "false"));
            coordinatesHudEnabled = Boolean.parseBoolean(p.getProperty("hud.coordinates", "false"));
            armorHudEnabled = Boolean.parseBoolean(p.getProperty("hud.armor", "false"));
            potionHudEnabled = Boolean.parseBoolean(p.getProperty("hud.potions", "false"));
            outlineWidth = Math.max(1, Math.min(5, Integer.parseInt(p.getProperty("outline.width", "2"))));
            oreRange = clampRange(Integer.parseInt(p.getProperty("ore.range", "32")));
            espRange = clampEspRange(Integer.parseInt(p.getProperty("esp.range", "48")));
            espShowNames = Boolean.parseBoolean(p.getProperty("esp.show_names", "true"));
            espShowDistance = Boolean.parseBoolean(p.getProperty("esp.show_distance", "true"));
            playerEspColor = parseColor(p.getProperty("esp.player_color", "FF4040"), 0xFF4040);
            mobEspColor = parseColor(p.getProperty("esp.mob_color", "B060FF"), 0xB060FF);
            passiveMobsEspEnabled = Boolean.parseBoolean(p.getProperty("esp.passive.enabled", "true"));
            neutralMobsEspEnabled = Boolean.parseBoolean(p.getProperty("esp.neutral.enabled", "true"));
            hostileMobsEspEnabled = Boolean.parseBoolean(p.getProperty("esp.hostile.enabled", "true"));
            passiveMobsEspColor = parseColor(p.getProperty("esp.passive.color", p.getProperty("esp.mob_color", "45E879")), 0x45E879);
            neutralMobsEspColor = parseColor(p.getProperty("esp.neutral.color", "FFD83D"), 0xFFD83D);
            hostileMobsEspColor = parseColor(p.getProperty("esp.hostile.color", "FF4040"), 0xFF4040);
            mobEspColor = passiveMobsEspColor;
            for (int i = 0; i < ORE_NAMES.length; i++) {
                oreEnabled[i] = Boolean.parseBoolean(p.getProperty("ore." + ORE_KEYS[i] + ".enabled", "true"));
                try { oreColors[i] = Integer.parseInt(p.getProperty("ore." + ORE_KEYS[i] + ".color", Integer.toString(DEFAULT_ORE_COLORS[i])), 16); }
                catch (NumberFormatException ignored) { oreColors[i] = DEFAULT_ORE_COLORS[i]; }
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("[OreVision] Config load failed: " + e.getMessage());
        }
    }
    public static int clampRange(int value) { return Math.max(16, Math.min(128, value)); }
    public static int clampEspRange(int value) { return Math.max(16, Math.min(96, value)); }
    private static int parseColor(String value, int fallback) {
        try { return Integer.parseInt(value, 16) & 0xFFFFFF; }
        catch (NumberFormatException ignored) { return fallback; }
    }
    public static void save() {
        Properties p = new Properties();
        p.setProperty("xray.enabled", Boolean.toString(xrayEnabled));
        p.setProperty("players.enabled", Boolean.toString(playersEnabled));
        p.setProperty("mobs.enabled", Boolean.toString(mobsEnabled));
        p.setProperty("tracers.enabled", Boolean.toString(tracersEnabled));
        p.setProperty("hud.coordinates", Boolean.toString(coordinatesHudEnabled));
        p.setProperty("hud.armor", Boolean.toString(armorHudEnabled));
        p.setProperty("hud.potions", Boolean.toString(potionHudEnabled));
        p.setProperty("outline.width", Integer.toString(outlineWidth));
        p.setProperty("ore.range", Integer.toString(oreRange));
        p.setProperty("esp.range", Integer.toString(espRange));
        p.setProperty("esp.show_names", Boolean.toString(espShowNames));
        p.setProperty("esp.show_distance", Boolean.toString(espShowDistance));
        p.setProperty("esp.player_color", String.format("%06X", playerEspColor & 0xFFFFFF));
        p.setProperty("esp.mob_color", String.format("%06X", passiveMobsEspColor & 0xFFFFFF));
        p.setProperty("esp.passive.enabled", Boolean.toString(passiveMobsEspEnabled));
        p.setProperty("esp.neutral.enabled", Boolean.toString(neutralMobsEspEnabled));
        p.setProperty("esp.hostile.enabled", Boolean.toString(hostileMobsEspEnabled));
        p.setProperty("esp.passive.color", String.format("%06X", passiveMobsEspColor & 0xFFFFFF));
        p.setProperty("esp.neutral.color", String.format("%06X", neutralMobsEspColor & 0xFFFFFF));
        p.setProperty("esp.hostile.color", String.format("%06X", hostileMobsEspColor & 0xFFFFFF));
        for (int i = 0; i < ORE_NAMES.length; i++) {
            p.setProperty("ore." + ORE_KEYS[i] + ".enabled", Boolean.toString(oreEnabled[i]));
            p.setProperty("ore." + ORE_KEYS[i] + ".color", String.format("%06X", oreColors[i] & 0xFFFFFF));
        }
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) { p.store(writer, "OreVision configuration"); }
        } catch (IOException e) { System.err.println("[OreVision] Config save failed: " + e.getMessage()); }
    }
}