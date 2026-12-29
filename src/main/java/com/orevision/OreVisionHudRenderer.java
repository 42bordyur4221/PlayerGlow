package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lightweight, independently toggleable in-game HUD widgets. */
@EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
public final class OreVisionHudRenderer {
    private static final int TEXT = 0xFFF1F6FC;
    private static final int MUTED = 0xFF9CB0C5;
    private static final int PANEL = 0x990B1420;
    private OreVisionHudRenderer() {}

    @SubscribeEvent
    public static void renderHud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int width = g.guiWidth();
        int height = g.guiHeight();
        if (OreVisionConfig.coordinatesHudEnabled) drawCoordinates(g, mc);
        if (OreVisionConfig.armorHudEnabled) drawArmor(g, mc, height);
        if (OreVisionConfig.potionHudEnabled) drawPotions(g, mc, width);
        if (OreVisionConfig.miniMapEnabled) drawMiniMap(g, mc, width);
        if (OreVisionConfig.tracersEnabled) drawTracers(g, mc, width, height);
    }

    /**
     * Tracers are drawn in the GUI layer rather than the world layer.
     * Their start point is therefore always the fixed screen center/crosshair,
     * independent of camera bob, roll, or shake effects.
     */
    private static void drawTracers(GuiGraphics g, Minecraft mc, int width, int height) {
        if (mc.level == null || mc.player == null || width <= 0 || height <= 0) return;

        var camera = mc.gameRenderer.getMainCamera();
        var cameraPos = camera.getPosition();
        // Minecraft's camera looks along local -Z. Transform world positions
        // by the inverse camera rotation to get stable camera-space coordinates.
        var inverseRotation = new org.joml.Quaternionf(camera.rotation()).conjugate();
        float partial = 1.0F;
        double fov = Math.toRadians(mc.options.fov().get());
        double focal = (height * 0.5) / Math.tan(fov * 0.5);
        double centerX = width * 0.5;
        double centerY = height * 0.5;
        var area = mc.player.getBoundingBox().inflate(OreVisionConfig.espRange);

        for (var target : mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, area,
                entity -> entity.isAlive() && entity != mc.player
                        && mc.player.distanceTo(entity) <= OreVisionConfig.espRange)) {
            int color;
            if (target instanceof net.minecraft.world.entity.player.Player) {
                color = OreVisionConfig.playerEspColor;
            } else if (target instanceof net.minecraft.world.entity.monster.Enemy) {
                color = OreVisionConfig.hostileMobsEspColor;
            } else if (target instanceof net.minecraft.world.entity.NeutralMob) {
                color = OreVisionConfig.neutralMobsEspColor;
            } else {
                color = OreVisionConfig.passiveMobsEspColor;
            }

            var targetPos = target.getPosition(partial).add(0.0, target.getBbHeight() * 0.5, 0.0);
            var relative = targetPos.subtract(cameraPos);
            var viewPos = new org.joml.Vector3f((float) relative.x, (float) relative.y, (float) relative.z);
            inverseRotation.transform(viewPos);

            // In camera space, visible objects have a negative Z coordinate.
            double depth = -viewPos.z;
            if (depth <= 0.05) continue;

            double screenX = centerX + viewPos.x * focal / depth;
            double screenY = centerY - viewPos.y * focal / depth;
            if (!Double.isFinite(screenX) || !Double.isFinite(screenY)) continue;

            drawTracerLine(g, centerX, centerY, screenX, screenY, color);
        }
    }

    private static void drawTracerLine(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0 || length > 100000.0) return;
        g.pose().pushPose();
        g.pose().translate(x1, y1, 0.0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        g.fill(0, -1, (int) length, 1, 0xFF000000 | (color & 0xFFFFFF));
        g.pose().popPose();
    }


    /** Terrain minimap backed by the same persistent block atlas as the world map. */
    private static void drawMiniMap(GuiGraphics g, Minecraft mc, int screenWidth) {
        final int size = 132;
        final int mapSize = 112;
        final int range = mapSize / 2;
        final int x = screenWidth - size - 10;
        final int y = 10;
        final int mapX = x + 10;
        final int mapY = y + 18;
        final int centerX = mapX + range;
        final int centerY = mapY + range;
        int playerX = mc.player.getBlockX();
        int playerZ = mc.player.getBlockZ();

        g.fill(x, y, x + size, y + size, 0xE910141C);
        g.fill(x, y, x + size, y + 2, 0xFF9B8CFF);
        g.drawString(mc.font, Component.literal("OREVISION"), x + 7, y + 5, TEXT, false);

        // Draw one 2x2 screen tile per 2x2 terrain blocks. This keeps the
        // same map footprint while reducing draw calls by 4x.
        for (int dz = -range; dz < range; dz += 2) {
            for (int dx = -range; dx < range; dx += 2) {
                int color = OreVisionWorldMap.colorAt(playerX + dx, playerZ + dz);
                g.fill(centerX + dx, centerY + dz, centerX + dx + 2, centerY + dz + 2, color);
            }
        }

        // Nearby entities are drawn over the terrain, not instead of it.
        var area = mc.player.getBoundingBox().inflate(range);
        for (var entity : mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, area,
                e -> e.isAlive() && e != mc.player && mc.player.distanceTo(e) <= range)) {
            int dotX = centerX + (int)Math.round(entity.getX() - mc.player.getX());
            int dotY = centerY + (int)Math.round(entity.getZ() - mc.player.getZ());
            if (dotX < mapX || dotX >= mapX + mapSize || dotY < mapY || dotY >= mapY + mapSize) continue;
            int color = entity instanceof net.minecraft.world.entity.player.Player
                    || entity instanceof net.minecraft.world.entity.monster.Enemy ? 0xFFFF5555
                    : entity instanceof net.minecraft.world.entity.NeutralMob ? 0xFFFFD34E : 0xFF55E58A;
            g.fill(dotX - 2, dotY - 2, dotX + 3, dotY + 3, 0xFF151820);
            g.fill(dotX - 1, dotY - 1, dotX + 2, dotY + 2, color);
        }

        // Player marker with a small direction needle.
        g.fill(centerX - 4, centerY - 4, centerX + 5, centerY + 5, 0xFF171923);
        g.fill(centerX - 2, centerY - 2, centerX + 3, centerY + 3, 0xFFFFFFFF);
        g.fill(centerX - 1, centerY - 1, centerX + 2, centerY + 2, 0xFF9B8CFF);
        g.drawString(mc.font, "X " + playerX + "  Z " + playerZ, x + 7, y + size - 11, MUTED, false);
    }

    private static void drawCoordinates(GuiGraphics g, Minecraft mc) {
        var player = mc.player;
        String coords = String.format(Locale.ROOT, "XYZ  %.1f  /  %.1f  /  %.1f", player.getX(), player.getY(), player.getZ());
        String facing = "Направление: " + player.getDirection().getName().toUpperCase(Locale.ROOT);
        int w = Math.max(mc.font.width(coords), mc.font.width(facing)) + 16;
        int x = OreVisionConfig.hudCoordinatesX, y = OreVisionConfig.hudCoordinatesY;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(OreVisionConfig.hudCoordinatesScale / 100.0F, OreVisionConfig.hudCoordinatesScale / 100.0F, 1.0F);
        g.fill(0, 0, w, 32, PANEL);
        g.fill(0, 0, 2, 32, 0xFF35C8F4);
        g.drawString(mc.font, Component.literal(coords), 7, 5, TEXT, true);
        g.drawString(mc.font, Component.literal(facing), 7, 18, MUTED, true);
        g.pose().popPose();
    }

    private static void drawArmor(GuiGraphics g, Minecraft mc, int height) {
        List<String> lines = new ArrayList<>();
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            String name = stack.getHoverName().getString();
            if (stack.isDamageableItem()) {
                int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                int percent = Math.round(remaining * 100.0f / stack.getMaxDamage());
                lines.add(name + "  " + percent + "%");
            } else lines.add(name);
        }
        if (lines.isEmpty()) lines.add("Броня не надета");
        int boxHeight = lines.size() * 12 + 10;
        int y = OreVisionConfig.hudArmorY < 0 ? height - Math.round(boxHeight * OreVisionConfig.hudArmorScale / 100.0F) - 8 : OreVisionConfig.hudArmorY;
        int x = OreVisionConfig.hudArmorX;
        int boxWidth = 0;
        for (String line : lines) boxWidth = Math.max(boxWidth, mc.font.width(line));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(OreVisionConfig.hudArmorScale / 100.0F, OreVisionConfig.hudArmorScale / 100.0F, 1.0F);
        g.fill(0, 0, boxWidth + 16, boxHeight, PANEL);
        g.fill(0, 0, 2, boxHeight, 0xFF35C8F4);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, Component.literal(lines.get(i)), 7, 5 + i * 12, TEXT, true);
        g.pose().popPose();
    }

    private static void drawPotions(GuiGraphics g, Minecraft mc, int screenWidth) {
        List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
        if (effects.isEmpty()) return;
        int maxWidth = 0;
        List<String> lines = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            String name = Component.translatable(effect.getDescriptionId()).getString();
            int ticks = Math.max(0, effect.getDuration());
            String duration = String.format(Locale.ROOT, "%d:%02d", ticks / 1200, (ticks / 20) % 60);
            String line = name + "  " + duration;
            lines.add(line);
            maxWidth = Math.max(maxWidth, mc.font.width(line));
        }
        int x = OreVisionConfig.hudPotionsX < 0 ? screenWidth - Math.round((maxWidth + 16) * OreVisionConfig.hudPotionsScale / 100.0F) - 8 : OreVisionConfig.hudPotionsX;
        int y = OreVisionConfig.hudPotionsY;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(OreVisionConfig.hudPotionsScale / 100.0F, OreVisionConfig.hudPotionsScale / 100.0F, 1.0F);
        g.fill(0, 0, maxWidth + 16, 10 + lines.size() * 12, PANEL);
        g.fill(0, 0, 2, 10 + lines.size() * 12, 0xFF35C8F4);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, Component.literal(lines.get(i)), 8, 5 + i * 12, TEXT, true);
        g.pose().popPose();
    }
}