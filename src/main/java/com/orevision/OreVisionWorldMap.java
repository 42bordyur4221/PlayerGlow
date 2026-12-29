package com.orevision;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Properties;

/** Persistent block-colour atlas shared by the minimap and world map. */
public final class OreVisionWorldMap {
    private static final Map<Long, int[]> EXPLORED = new HashMap<>();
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
                    String value = properties.getProperty(key, "");
                    int[] pixels = new int[256];
                    if (value.length() == 1536) {
                        for (int i = 0; i < 256; i++) pixels[i] = 0xFF000000 | Integer.parseInt(value.substring(i * 6, i * 6 + 6), 16);
                    } else {
                        int legacy = 0xFF000000 | Integer.parseInt(value, 16);
                        java.util.Arrays.fill(pixels, legacy);
                    }
                    EXPLORED.put(packed, pixels);
                } catch (NumberFormatException ignored) {}
            }
        } catch (Exception e) {
            System.err.println("[OreVision] Map data load failed: " + e.getMessage());
        }
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        ensureWorld(mc);

        // Process at most one new chunk per game tick. The previous implementation
        // sampled as many as 289 chunks (74k block lookups) in a single tick.
        ChunkPos center = mc.player.chunkPosition();
        int selectedX = 0;
        int selectedZ = 0;
        int bestDistance = Integer.MAX_VALUE;
        boolean found = false;

        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance >= bestDistance) continue;
                int cx = center.x + dx;
                int cz = center.z + dz;
                if (!mc.level.hasChunk(cx, cz)) continue;
                if (EXPLORED.containsKey(ChunkPos.asLong(cx, cz))) continue;
                selectedX = cx;
                selectedZ = cz;
                bestDistance = distance;
                found = true;
            }
        }

        if (found) {
            long packed = ChunkPos.asLong(selectedX, selectedZ);
            int[] pixels = new int[256];
            int[] heights = new int[256];
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    int wx = selectedX * 16 + lx;
                    int wz = selectedZ * 16 + lz;
                    int surface = mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                    heights[lz * 16 + lx] = surface;
                    pos.set(wx, Math.max(mc.level.getMinBuildHeight(), surface - 1), wz);
                    BlockState state = mc.level.getBlockState(pos);
                    int color = state.getMapColor(mc.level, pos).col;
                    if (color == 0) color = 0x454545;
                    pixels[lz * 16 + lx] = 0xFF000000 | (color & 0xFFFFFF);
                }
            }

            // Directional hill shading makes slopes, ridges and valleys readable
            // while retaining the actual map colour of every surface block.
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    int west = heights[lz * 16 + Math.max(0, lx - 1)];
                    int east = heights[lz * 16 + Math.min(15, lx + 1)];
                    int north = heights[Math.max(0, lz - 1) * 16 + lx];
                    int south = heights[Math.min(15, lz + 1) * 16 + lx];
                    double shade = 1.0 + ((west - east) + (north - south) * 0.7) * 0.022;
                    shade = Math.max(0.72, Math.min(1.28, shade));
                    int index = lz * 16 + lx;
                    pixels[index] = shadeColor(pixels[index], shade);
                }
            }
            EXPLORED.put(packed, pixels);
            if (System.currentTimeMillis() - lastSave > 30000) save();
        }
    }


    private static int shadeColor(int argb, double shade) {
        int r = Math.min(255, (int)(((argb >>> 16) & 255) * shade));
        int g = Math.min(255, (int)(((argb >>> 8) & 255) * shade));
        int b = Math.min(255, (int)((argb & 255) * shade));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public static int colorAt(int blockX, int blockZ) {
        int cx = Math.floorDiv(blockX, 16);
        int cz = Math.floorDiv(blockZ, 16);
        int[] pixels = EXPLORED.get(ChunkPos.asLong(cx, cz));
        if (pixels == null) return 0xFF252A32;
        int lx = Math.floorMod(blockX, 16);
        int lz = Math.floorMod(blockZ, 16);
        return pixels[lz * 16 + lx];
    }

    public static void save() {
        if (worldKey.isEmpty()) return;
        Properties properties = new Properties();
        EXPLORED.forEach((key, pixels) -> {
            StringBuilder value = new StringBuilder(1536);
            for (int color : pixels) value.append(String.format("%06X", color & 0xFFFFFF));
            properties.setProperty(Long.toString(key), value.toString());
        });
        try {
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) { properties.store(writer, "OreVision explored terrain pixels"); }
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

    public static int exploredCount() { return EXPLORED.size(); }

    public static final class OreVisionMapScreen extends Screen {
        private double zoom = 2.0;
        private double offsetX, offsetZ;
        private boolean dragging;
        private double lastMouseX, lastMouseY;
        private final Map<Long, DynamicTexture> chunkTextures = new HashMap<>();
        private final Map<Long, ResourceLocation> chunkTextureLocations = new HashMap<>();
        private final Set<Long> dirtyChunkTextures = new HashSet<>();

        private void drawChunkTexture(GuiGraphics g, long packed, int[] pixels,
                                      int screenX, int screenY, int drawSize) {
            Minecraft mc = Minecraft.getInstance();
            DynamicTexture texture = chunkTextures.get(packed);
            ResourceLocation location = chunkTextureLocations.get(packed);
            if (texture == null || dirtyChunkTextures.remove(packed)) {
                if (texture != null && location != null) mc.getTextureManager().release(location);
                NativeImage image = new NativeImage(NativeImage.Format.RGBA, 16, 16, false);
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int argb = pixels[z * 16 + x];
                        // NativeImage RGBA storage uses ABGR-packed integers.
                        int abgr = (argb & 0xFF00FF00)
                            | ((argb & 0x00FF0000) >>> 16)
                            | ((argb & 0x000000FF) << 16);
                        image.setPixelRGBA(x, z, abgr);
                    }
                }
                texture = new DynamicTexture(image);
                texture.setFilter(false, false);
                // Force nearest-neighbour sampling on the actual OpenGL texture.
                // Some GUI render paths can restore linear filtering after setFilter().
                texture.bind();
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                location = mc.getTextureManager().register(
                    "orevision/map_chunk_" + Long.toUnsignedString(packed, 16), texture);
                chunkTextures.put(packed, texture);
                chunkTextureLocations.put(packed, location);
            }
            // Re-assert nearest filtering immediately before sampling this tile.
            texture.bind();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            g.blit(location, screenX, screenY, drawSize, drawSize,
                0.0F, 0.0F, 16, 16, 16, 16);
        }

        private void releaseChunkTextures() {
            if (minecraft == null) return;
            for (ResourceLocation location : chunkTextureLocations.values()) {
                minecraft.getTextureManager().release(location);
            }
            chunkTextureLocations.clear();
            chunkTextures.clear();
            dirtyChunkTextures.clear();
        }

        protected OreVisionMapScreen() { super(Component.literal("OreVision World Map")); }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(0, 0, width, height, 0xFF10141C);
            g.fill(0, 0, width, 42, 0xFF20232D);
            g.fill(0, 40, width, 42, 0xFF9B8CFF);
            g.drawString(font, "OREVISION  /  WORLD MAP", 18, 13, 0xFFF2F1F5, false);
            g.drawString(font, "Исследовано чанков: " + EXPLORED.size(), width - 190, 13, 0xFFB9B6C8, false);

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                int playerX = mc.player.getBlockX();
                int playerZ = mc.player.getBlockZ();
                // The map transform is expressed relative to the player, while offsets
                // control the viewport center. Zooming adjusts those offsets so the
                // world coordinate under the mouse remains under the cursor.
                double centerX = width / 2.0 + offsetX;
                double centerY = (42.0 + height - 36.0) / 2.0 + offsetZ;

                int minWorldX = playerX + (int)Math.floor((0.0 - centerX) / zoom);
                int maxWorldX = playerX + (int)Math.ceil((width - centerX) / zoom);
                int minWorldZ = playerZ + (int)Math.floor((42.0 - centerY) / zoom);
                int maxWorldZ = playerZ + (int)Math.ceil((height - 36.0 - centerY) / zoom);
                int minChunkX = Math.floorDiv(minWorldX, 16) - 1;
                int maxChunkX = Math.floorDiv(maxWorldX, 16) + 1;
                int minChunkZ = Math.floorDiv(minWorldZ, 16) - 1;
                int maxChunkZ = Math.floorDiv(maxWorldZ, 16) + 1;

                // Xaero-like tile rendering: each explored chunk is a tiny 16x16
                // nearest-filter texture. Only visible chunks are drawn; no full-screen
                // pixel loop or thousands of per-block GUI rectangles are needed.
                g.enableScissor(0, 42, width, height - 36);
                for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                    for (int cx = minChunkX; cx <= maxChunkX; cx++) {
                        long packed = ChunkPos.asLong(cx, cz);
                        int[] pixels = EXPLORED.get(packed);
                        if (pixels == null) continue;
                        int blockX = cx * 16;
                        int blockZ = cz * 16;
                        int left = (int)Math.floor(centerX + (blockX - playerX) * zoom);
                        int top = (int)Math.floor(centerY + (blockZ - playerZ) * zoom);
                        int size = Math.max(1, (int)Math.ceil(16.0 * zoom));
                        drawChunkTexture(g, packed, pixels, left, top, size);
                    }
                }
                g.disableScissor();

                // Flush chunk texture batches before drawing text and HUD markers.
                // This prevents texture/render-state batching from leaking into
                // the font pass on graphics backends with deferred GUI buffers.
                g.flush();

                int markerX = (int)centerX;
                int markerY = (int)centerY;
                g.fill(markerX - 5, markerY - 5, markerX + 6, markerY + 6, 0xFFFFFFFF);
                g.fill(markerX - 3, markerY - 3, markerX + 4, markerY + 4, 0xFF9B8CFF);
                g.drawString(font, "X " + playerX + "   Z " + playerZ, 18, height - 25, 0xFFF2F1F5, false);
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
            double oldZoom = zoom;
            double nextZoom = Math.max(1.0, Math.min(12.0,
                oldZoom * (sy > 0 ? 1.2 : 1.0 / 1.2)));
            if (nextZoom == oldZoom) return true;

            // Ignore the header/footer and clamp the anchor to the actual map area.
            double anchorX = Math.max(0.0, Math.min(width, x));
            double mapTop = 42.0;
            double mapBottom = height - 36.0;
            double anchorY = Math.max(mapTop, Math.min(mapBottom, y));

            double centerX = width / 2.0 + offsetX;
            double centerY = (mapTop + mapBottom) / 2.0 + offsetZ;
            double worldDeltaX = (anchorX - centerX) / oldZoom;
            double worldDeltaZ = (anchorY - centerY) / oldZoom;

            // Keep the exact world point beneath the cursor stationary on screen.
            double nextCenterX = anchorX - worldDeltaX * nextZoom;
            double nextCenterY = anchorY - worldDeltaZ * nextZoom;
            offsetX = nextCenterX - width / 2.0;
            offsetZ = nextCenterY - (mapTop + mapBottom) / 2.0;
            zoom = nextZoom;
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
            releaseChunkTextures();
            if (minecraft != null) minecraft.setScreen(null);
        }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}