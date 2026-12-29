package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.glfw.GLFW;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Explored-chunk atlas. Only chunks actually loaded around the player are recorded. */
public final class OreVisionWorldMap {
    private static final Map<Long, Integer> EXPLORED = new HashMap<>();
    private static String worldKey = "";
    private static long lastSave;
    private OreVisionWorldMap() {}

    private static String currentWorldKey(Minecraft mc) {
        String server = mc.getCurrentServer() == null ? "singleplayer" : mc.getCurrentServer().ip;
        String dimension = mc.level == null ? "unknown" : mc.level.dimension().location().toString();
        return Integer.toHexString((server + "|" + dimension).hashCode());
    }

    private static Path file() {
        return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("orevision-map-" + worldKey + ".dat");
    }

    private static void ensureWorld(Minecraft mc) {
        String next = currentWorldKey(mc);
        if (next.equals(worldKey)) return;
        worldKey = next;
        EXPLORED.clear();
        Path path = file();
        if (!Files.exists(path)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
            for (String key : properties.stringPropertyNames()) {
                try {
                    long packed = Long.parseLong(key);
                    int color = Integer.parseInt(properties.getProperty(key), 16);
                    EXPLORED.put(packed, color);
                } catch (NumberFormatException ignored) {}
            }
        } catch (Exception e) {
            System.err.println("[OreVision] Map data load failed: " + e.getMessage());
        }
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        ensureWorld(mc);
        ChunkPos center = mc.player.chunkPosition();
        boolean changed = false;
        for (int cx = center.x - 8; cx <= center.x + 8; cx++) {
            for (int cz = center.z - 8; cz <= center.z + 8; cz++) {
                if (!mc.level.hasChunk(cx, cz)) continue;
                long packed = ChunkPos.asLong(cx, cz);
                if (EXPLORED.containsKey(packed)) continue;
                int surface = mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, cx * 16 + 8, cz * 16 + 8);
                int color = surface <= 5 ? 0xFF426D9A : surface > 110 ? 0xFF8D887D : surface > 75 ? 0xFF6D8C68 : 0xFF477C50;
                EXPLORED.put(packed, color);
                changed = true;
            }
        }
        if (changed && System.currentTimeMillis() - lastSave > 5000) save();
    }

    public static void save() {
        if (worldKey.isEmpty()) return;
        Properties properties = new Properties();
        EXPLORED.forEach((key, color) -> properties.setProperty(Long.toString(key), String.format("%06X", color & 0xFFFFFF)));
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) { properties.store(writer, "OreVision explored chunks"); }
            lastSave = System.currentTimeMillis();
        } catch (Exception e) {
            System.err.println("[OreVision] Map data save failed: " + e.getMessage());
        }
    }

    public static void open(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        ensureWorld(mc);
        mc.setScreen(new OreVisionMapScreen());
    }

    public static Map<Long, Integer> explored() { return EXPLORED; }

    public static final class OreVisionMapScreen extends Screen {
        private double zoom = 3.0;
        private double offsetX, offsetZ;
        private boolean dragging;
        private double lastMouseX, lastMouseY;

        protected OreVisionMapScreen() { super(Component.literal("OreVision World Map")); }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(0, 0, width, height, 0xF010141C);
            g.fill(0, 0, width, 42, 0xFF20232D);
            g.fill(0, 40, width, 42, 0xFF9B8CFF);
            g.drawString(font, "OREVISION  /  WORLD MAP", 18, 13, 0xFFF2F1F5, false);
            g.drawString(font, "Исследовано чанков: " + EXPLORED.size(), width - 190, 13, 0xFFB9B6C8, false);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double scale = zoom;
                double centerX = width / 2.0 + offsetX;
                double centerY = height / 2.0 + offsetZ;
                int playerChunkX = mc.player.chunkPosition().x;
                int playerChunkZ = mc.player.chunkPosition().z;
                int cell = Math.max(2, (int)Math.round(16 * scale));
                for (var entry : EXPLORED.entrySet()) {
                    int cx = ChunkPos.getX(entry.getKey());
                    int cz = ChunkPos.getZ(entry.getKey());
                    int px = (int)Math.round(centerX + (cx - playerChunkX) * 16 * scale);
                    int py = (int)Math.round(centerY + (cz - playerChunkZ) * 16 * scale);
                    if (px + cell < 0 || py + cell < 42 || px > width || py > height - 38) continue;
                    g.fill(px, py, px + cell - 1, py + cell - 1, entry.getValue());
                    g.fill(px, py, px + cell, py + 1, 0x55303030);
                }
                int markerX = (int)centerX;
                int markerY = (int)centerY;
                g.fill(markerX - 4, markerY - 4, markerX + 5, markerY + 5, 0xFFFFFFFF);
                g.fill(markerX - 2, markerY - 2, markerX + 3, markerY + 3, 0xFF9B8CFF);
                g.drawString(font, "X " + mc.player.getBlockX() + "   Z " + mc.player.getBlockZ(), 18, height - 25, 0xFFF2F1F5, false);
            }
            g.drawString(font, "Колесо — масштаб   •   ЛКМ + движение — перемещение   •   M / Esc — закрыть",
                18, height - 12, 0xFFB9B6C8, false);
            super.render(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            if (button == 0) { dragging = true; lastMouseX = x; lastMouseY = y; return true; }
            return super.mouseClicked(x, y, button);
        }

        @Override
        public boolean mouseReleased(double x, double y, int button) {
            if (button == 0) { dragging = false; return true; }
            return super.mouseReleased(x, y, button);
        }

        @Override
        public void mouseMoved(double x, double y) {
            if (dragging) {
                offsetX += x - lastMouseX;
                offsetZ += y - lastMouseY;
            }
            lastMouseX = x;
            lastMouseY = y;
        }

        @Override
        public boolean mouseScrolled(double x, double y, double sx, double sy) {
            zoom = Math.max(0.5, Math.min(8.0, zoom * (sy > 0 ? 1.2 : 1.0 / 1.2)));
            return true;
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == GLFW.GLFW_KEY_M || keyCode == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public void onClose() {
            OreVisionWorldMap.save();
            if (minecraft != null) minecraft.setScreen(null);
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}
