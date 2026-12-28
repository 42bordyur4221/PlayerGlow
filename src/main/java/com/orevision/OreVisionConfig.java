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
    public static int outlineWidth = 2;
    private OreVisionConfig() {}
    public static void load() {
        if (!Files.exists(FILE)) { save(); return; }
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            p.load(reader);
            xrayEnabled = Boolean.parseBoolean(p.getProperty("xray.enabled", "false"));
            playersEnabled = Boolean.parseBoolean(p.getProperty("players.enabled", "false"));
            mobsEnabled = Boolean.parseBoolean(p.getProperty("mobs.enabled", "false"));
            outlineWidth = Math.max(1, Math.min(5, Integer.parseInt(p.getProperty("outline.width", "2"))));
        } catch (IOException | NumberFormatException e) {
            System.err.println("[OreVision] Config load failed: " + e.getMessage());
        }
    }
    public static void save() {
        Properties p = new Properties();
        p.setProperty("xray.enabled", Boolean.toString(xrayEnabled));
        p.setProperty("players.enabled", Boolean.toString(playersEnabled));
        p.setProperty("mobs.enabled", Boolean.toString(mobsEnabled));
        p.setProperty("outline.width", Integer.toString(outlineWidth));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) { p.store(writer, "OreVision configuration"); }
        } catch (IOException e) { System.err.println("[OreVision] Config save failed: " + e.getMessage()); }
    }
}