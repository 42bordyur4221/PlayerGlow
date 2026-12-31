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
    public static boolean autoMinerEnabled = false;
    public static int autoMinerRange = 32;
    public static boolean sixthSenseEnabled = false;
    public static int sixthSenseRange = 48;
    public static boolean coordinatesHudEnabled = false;
    public static boolean armorHudEnabled = false;
    public static boolean potionHudEnabled = false;
    public static boolean fullBrightEnabled = false;
    public static boolean freecamEnabled = false;
    public static double freecamSpeed = 0.5;
    public static boolean flyHackEnabled = false;
    public static double flyHackSpeed = 0.6;
    public static int keyXray = 5, keyXrayType = 1;
    public static int keyEsp = 4, keyEspType = 1;
    public static int keyFreecam = 71, keyFreecamType = 0;
    public static int keyFlyhack = 86, keyFlyhackType = 0;
    public static int hudCoordinatesX = 7, hudCoordinatesY = 7;
    public static int hudArmorX = 7, hudArmorY = -1;
    public static int hudPotionsX = -1, hudPotionsY = 7;
    public static int hudCoordinatesScale = 100, hudArmorScale = 100, hudPotionsScale = 100;
    public static int outlineWidth = 2;
    public static int oreRange = 32;
    public static int espRange = 48;
    public static boolean espShowNames = true;
    public static boolean espShowDistance = true;
    public static boolean espShowMobDistance = true;
    public static int playerEspColor = 0xFF4040;
    public static boolean spectatorsEspEnabled = true;
    public static int spectatorEspColor = 0xB060FF;
    public static boolean espShowGameMode = true;
    public static int survivalEspColor = 0x35D9FF;
    public static int creativeEspColor = 0xFFD83D;
    public static boolean menuAnimationsEnabled = true;
    public static int menuAccentColor = 0xFF9B8CFF;
    public static int menuAccentDarkColor = 0xFF6256B8;
    public static int menuPanelColor = 0xFF161822;
    public static int menuCardColor = 0xFF232530;
    public static int menuCardHoverColor = 0xFF333542;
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
            autoMinerEnabled = Boolean.parseBoolean(p.getProperty("auto_miner.enabled", "false"));
            autoMinerRange = Math.max(8, Math.min(48, Integer.parseInt(p.getProperty("auto_miner.range", "32"))));
            sixthSenseEnabled = Boolean.parseBoolean(p.getProperty("sixth_sense.enabled", "false"));
            sixthSenseRange = Math.max(8, Math.min(96, Integer.parseInt(p.getProperty("sixth_sense.range", "48"))));
            coordinatesHudEnabled = Boolean.parseBoolean(p.getProperty("hud.coordinates", "false"));
            armorHudEnabled = Boolean.parseBoolean(p.getProperty("hud.armor", "false"));
            potionHudEnabled = Boolean.parseBoolean(p.getProperty("hud.potions", "false"));
            fullBrightEnabled = Boolean.parseBoolean(p.getProperty("fullbright.enabled", "false"));
            freecamEnabled = Boolean.parseBoolean(p.getProperty("freecam.enabled", "false"));
            freecamSpeed = clampFreecamSpeed(Double.parseDouble(p.getProperty("freecam.speed", "0.5")));
            flyHackEnabled = Boolean.parseBoolean(p.getProperty("flyhack.enabled", "false"));
            flyHackSpeed = clampFlyHackSpeed(Double.parseDouble(p.getProperty("flyhack.speed", "0.6")));
            keyXray = Integer.parseInt(p.getProperty("key.xray.code", "5"));
            keyXrayType = Integer.parseInt(p.getProperty("key.xray.type", "1"));
            keyEsp = Integer.parseInt(p.getProperty("key.esp.code", "4"));
            keyEspType = Integer.parseInt(p.getProperty("key.esp.type", "1"));
            keyFreecam = Integer.parseInt(p.getProperty("key.freecam.code", "71"));
            keyFreecamType = Integer.parseInt(p.getProperty("key.freecam.type", "0"));
            keyFlyhack = Integer.parseInt(p.getProperty("key.flyhack.code", "86"));
            keyFlyhackType = Integer.parseInt(p.getProperty("key.flyhack.type", "0"));
            hudCoordinatesX = Math.max(0, Integer.parseInt(p.getProperty("hud.coordinates.x", "7")));
            hudCoordinatesY = Math.max(0, Integer.parseInt(p.getProperty("hud.coordinates.y", "7")));
            hudArmorX = Integer.parseInt(p.getProperty("hud.armor.x", "7"));
            hudArmorY = Integer.parseInt(p.getProperty("hud.armor.y", "-1"));
            hudPotionsX = Integer.parseInt(p.getProperty("hud.potions.x", "-1"));
            hudPotionsY = Math.max(0, Integer.parseInt(p.getProperty("hud.potions.y", "7")));
            hudCoordinatesScale = clampHudScale(Integer.parseInt(p.getProperty("hud.coordinates.scale", "100")));
            hudArmorScale = clampHudScale(Integer.parseInt(p.getProperty("hud.armor.scale", "100")));
            hudPotionsScale = clampHudScale(Integer.parseInt(p.getProperty("hud.potions.scale", "100")));
            outlineWidth = Math.max(1, Math.min(5, Integer.parseInt(p.getProperty("outline.width", "2"))));
            oreRange = clampRange(Integer.parseInt(p.getProperty("ore.range", "32")));
            espRange = clampEspRange(Integer.parseInt(p.getProperty("esp.range", "48")));
            espShowNames = Boolean.parseBoolean(p.getProperty("esp.show_names", "true"));
            espShowDistance = Boolean.parseBoolean(p.getProperty("esp.show_distance", "true"));
            espShowMobDistance = Boolean.parseBoolean(p.getProperty("esp.mob_show_distance", "true"));
            playerEspColor = parseColor(p.getProperty("esp.player_color", "FF4040"), 0xFF4040);
            spectatorsEspEnabled = Boolean.parseBoolean(p.getProperty("esp.spectators.enabled", "true"));
            spectatorEspColor = parseColor(p.getProperty("esp.spectators.color", "B060FF"), 0xB060FF);
            espShowGameMode = Boolean.parseBoolean(p.getProperty("esp.show_gamemode", "true"));
            survivalEspColor = parseColor(p.getProperty("esp.survival.color", "35D9FF"), 0x35D9FF);
            creativeEspColor = parseColor(p.getProperty("esp.creative.color", "FFD83D"), 0xFFD83D);
            menuAnimationsEnabled = Boolean.parseBoolean(p.getProperty("menu.animations", "true"));
            menuAccentColor = parseColor(p.getProperty("menu.accent", "9B8CFF"), 0x9B8CFF);
            menuAccentDarkColor = parseColor(p.getProperty("menu.accent_dark", "6256B8"), 0x6256B8);
            menuPanelColor = parseColor(p.getProperty("menu.panel", "161822"), 0x161822);
            menuCardColor = parseColor(p.getProperty("menu.card", "232530"), 0x232530);
            menuCardHoverColor = parseColor(p.getProperty("menu.card_hover", "333542"), 0x333542);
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
    public static double clampFlyHackSpeed(double value) { return Math.max(0.2, Math.min(3.0, value)); }
    public static double clampFreecamSpeed(double value) { return Math.max(0.25, Math.min(3.0, value)); }
    public static int clampHudScale(int value) { return Math.max(50, Math.min(200, value)); }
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
        p.setProperty("auto_miner.enabled", Boolean.toString(autoMinerEnabled));
        p.setProperty("auto_miner.range", Integer.toString(autoMinerRange));
        p.setProperty("sixth_sense.enabled", Boolean.toString(sixthSenseEnabled));
        p.setProperty("sixth_sense.range", Integer.toString(sixthSenseRange));
        p.setProperty("hud.coordinates", Boolean.toString(coordinatesHudEnabled));
        p.setProperty("hud.armor", Boolean.toString(armorHudEnabled));
        p.setProperty("hud.potions", Boolean.toString(potionHudEnabled));
        p.setProperty("fullbright.enabled", Boolean.toString(fullBrightEnabled));
        p.setProperty("freecam.enabled", Boolean.toString(freecamEnabled));
        p.setProperty("freecam.speed", Double.toString(freecamSpeed));
        p.setProperty("flyhack.enabled", Boolean.toString(flyHackEnabled));
        p.setProperty("flyhack.speed", Double.toString(flyHackSpeed));
        p.setProperty("key.xray.code", Integer.toString(keyXray));
        p.setProperty("key.xray.type", Integer.toString(keyXrayType));
        p.setProperty("key.esp.code", Integer.toString(keyEsp));
        p.setProperty("key.esp.type", Integer.toString(keyEspType));
        p.setProperty("key.freecam.code", Integer.toString(keyFreecam));
        p.setProperty("key.freecam.type", Integer.toString(keyFreecamType));
        p.setProperty("key.flyhack.code", Integer.toString(keyFlyhack));
        p.setProperty("key.flyhack.type", Integer.toString(keyFlyhackType));
        p.setProperty("hud.coordinates.x", Integer.toString(hudCoordinatesX));
        p.setProperty("hud.coordinates.y", Integer.toString(hudCoordinatesY));
        p.setProperty("hud.armor.x", Integer.toString(hudArmorX));
        p.setProperty("hud.armor.y", Integer.toString(hudArmorY));
        p.setProperty("hud.potions.x", Integer.toString(hudPotionsX));
        p.setProperty("hud.potions.y", Integer.toString(hudPotionsY));
        p.setProperty("hud.coordinates.scale", Integer.toString(hudCoordinatesScale));
        p.setProperty("hud.armor.scale", Integer.toString(hudArmorScale));
        p.setProperty("hud.potions.scale", Integer.toString(hudPotionsScale));
        p.setProperty("outline.width", Integer.toString(outlineWidth));
        p.setProperty("ore.range", Integer.toString(oreRange));
        p.setProperty("esp.range", Integer.toString(espRange));
        p.setProperty("esp.show_names", Boolean.toString(espShowNames));
        p.setProperty("esp.show_distance", Boolean.toString(espShowDistance));
        p.setProperty("esp.mob_show_distance", Boolean.toString(espShowMobDistance));
        p.setProperty("esp.player_color", String.format("%06X", playerEspColor & 0xFFFFFF));
        p.setProperty("esp.spectators.enabled", Boolean.toString(spectatorsEspEnabled));
        p.setProperty("esp.spectators.color", String.format("%06X", spectatorEspColor & 0xFFFFFF));
        p.setProperty("esp.show_gamemode", Boolean.toString(espShowGameMode));
        p.setProperty("esp.survival.color", String.format("%06X", survivalEspColor & 0xFFFFFF));
        p.setProperty("esp.creative.color", String.format("%06X", creativeEspColor & 0xFFFFFF));
        p.setProperty("menu.animations", Boolean.toString(menuAnimationsEnabled));
        p.setProperty("menu.accent", String.format("%06X", menuAccentColor & 0xFFFFFF));
        p.setProperty("menu.accent_dark", String.format("%06X", menuAccentDarkColor & 0xFFFFFF));
        p.setProperty("menu.panel", String.format("%06X", menuPanelColor & 0xFFFFFF));
        p.setProperty("menu.card", String.format("%06X", menuCardColor & 0xFFFFFF));
        p.setProperty("menu.card_hover", String.format("%06X", menuCardHoverColor & 0xFFFFFF));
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