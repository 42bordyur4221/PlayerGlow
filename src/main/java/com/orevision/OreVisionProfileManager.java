package com.orevision;

import net.neoforged.fml.loading.FMLPaths;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Named presets for module activation. Detailed module settings remain untouched. */
public final class OreVisionProfileManager {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("orevision-profiles.properties");
    private static final String[] MODULE_IDS = {"xray", "player_esp", "mob_esp", "tracers", "coordinates_hud", "armor_hud", "potion_hud"};

    private OreVisionProfileManager() {}

    public static void apply(String profile) {
        Properties p = read();
        for (String id : MODULE_IDS) {
            boolean enabled = Boolean.parseBoolean(p.getProperty(profile + "." + id, Boolean.toString(defaultValue(profile, id))));
            OreVisionModuleManager.setEnabled(id, enabled);
        }
        p.setProperty("active_profile", profile);
        write(p);
    }

    public static void saveCurrent(String profile) {
        Properties p = read();
        for (String id : MODULE_IDS) {
            boolean enabled = OreVisionModuleManager.find(id).map(OreVisionModule::isEnabled).orElse(false);
            p.setProperty(profile + "." + id, Boolean.toString(enabled));
        }
        p.setProperty("active_profile", profile);
        write(p);
    }

    public static String activeProfile() {
        return read().getProperty("active_profile", "custom");
    }

    private static boolean defaultValue(String profile, String id) {
        if ("mine".equals(profile)) return "xray".equals(id);
        if ("explore".equals(profile)) return false;
        if ("survival".equals(profile)) return "player_esp".equals(id) || "mob_esp".equals(id);
        return false;
    }

    private static Properties read() {
        Properties p = new Properties();
        if (!Files.exists(FILE)) return p;
        try (Reader reader = Files.newBufferedReader(FILE)) { p.load(reader); }
        catch (IOException e) { System.err.println("[OreVision] Profile load failed: " + e.getMessage()); }
        return p;
    }

    private static void write(Properties p) {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) { p.store(writer, "OreVision profiles"); }
        } catch (IOException e) { System.err.println("[OreVision] Profile save failed: " + e.getMessage()); }
    }
}
