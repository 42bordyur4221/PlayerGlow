package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Lightweight, independently toggleable in-game HUD widgets. */
@EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
public final class OreVisionHudRenderer {
    private static final int TEXT = 0xFFF1F6FC;
    private static final int MUTED = 0xFF9CB0C5;
    private static final int PANEL = 0x990B1420;
    private static final long SIXTH_SENSE_CONFIRM_MS = 250L;
    private static final long SIXTH_SENSE_FORGET_MS = 600L;
    private static final Map<UUID, Long> sixthSenseFirstSeen = new HashMap<>();
    private static final Map<UUID, Long> sixthSenseLastSeen = new HashMap<>();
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
        if (OreVisionConfig.tracersEnabled) drawTracers(g, mc, width, height);
        if (OreVisionConfig.sixthSenseEnabled) drawSixthSense(g, mc, width);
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
                entity -> entity != mc.player
                        && (entity instanceof net.minecraft.world.entity.player.Player p && p.isSpectator()
                            ? OreVisionConfig.spectatorsEspEnabled
                            : entity.isAlive())
                        && mc.player.distanceTo(entity) <= OreVisionConfig.espRange)) {
            int color;
            if (target instanceof net.minecraft.world.entity.player.Player playerTarget) {
                if (playerTarget.isSpectator()) {
                    if (!OreVisionConfig.spectatorsEspEnabled) continue;
                    color = OreVisionConfig.spectatorEspColor;
                } else {
                    color = OreVisionConfig.playerEspColor;
                }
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



    /**
     * Estimates whether another tracked player's view ray intersects the local
     * player's hitbox. This is client-side geometry, not server-side eye tracking.
     */
    private static void drawSixthSense(GuiGraphics g, Minecraft mc, int screenWidth) {
        if (mc.player == null || mc.level == null) return;
        long now = System.currentTimeMillis();
        var targetBox = mc.player.getBoundingBox().inflate(0.38);
        List<Player> lookingPlayers = new ArrayList<>();

        for (Player other : mc.level.players()) {
            if (other == mc.player || !other.isAlive() || other.isSpectator()) continue;
            UUID id = other.getUUID();
            double distance = mc.player.distanceTo(other);
            if (distance > OreVisionConfig.sixthSenseRange) {
                sixthSenseFirstSeen.remove(id);
                sixthSenseLastSeen.remove(id);
                continue;
            }

            // Require a clear line of sight: looking through a solid wall should
            // not trigger the warning, even if the mathematical ray crosses the hitbox.
            boolean hasVisualContact = other.hasLineOfSight(mc.player);
            Vec3 eye = other.getEyePosition(1.0F);
            Vec3 direction = other.getViewVector(1.0F).normalize();
            Vec3 end = eye.add(direction.scale(Math.min(OreVisionConfig.sixthSenseRange, distance + 2.0)));
            boolean aimedAtPlayer = hasVisualContact && targetBox.clip(eye, end).isPresent();

            if (aimedAtPlayer) {
                sixthSenseFirstSeen.putIfAbsent(id, now);
                sixthSenseLastSeen.put(id, now);
                Long firstSeen = sixthSenseFirstSeen.get(id);
                if (firstSeen != null && now - firstSeen >= SIXTH_SENSE_CONFIRM_MS) {
                    lookingPlayers.add(other);
                }
            } else {
                // A brief one-frame miss should not reset the confirmation timer.
                Long lastSeen = sixthSenseLastSeen.get(id);
                if (lastSeen == null || now - lastSeen > SIXTH_SENSE_FORGET_MS) {
                    sixthSenseFirstSeen.remove(id);
                    sixthSenseLastSeen.remove(id);
                }
            }
        }

        // Drop players who left the client-side entity list.
        Iterator<UUID> tracked = sixthSenseFirstSeen.keySet().iterator();
        while (tracked.hasNext()) {
            UUID id = tracked.next();
            boolean present = mc.level.players().stream().anyMatch(p -> p.getUUID().equals(id));
            Long lastSeen = sixthSenseLastSeen.get(id);
            if (!present || lastSeen == null || now - lastSeen > SIXTH_SENSE_FORGET_MS) {
                tracked.remove();
                sixthSenseLastSeen.remove(id);
            }
        }

        if (lookingPlayers.isEmpty()) return;
        lookingPlayers.sort(Comparator.comparingDouble(mc.player::distanceTo));
        int count = Math.min(3, lookingPlayers.size());
        List<String> lines = new ArrayList<>();
        lines.add("НА ТЕБЯ СМОТРЯТ");
        for (int i = 0; i < count; i++) {
            Player other = lookingPlayers.get(i);
            lines.add(other.getName().getString() + "  •  " + String.format(Locale.ROOT, "%.1f м", mc.player.distanceTo(other)) + "  •  " + getSixthSenseDirection(mc.player, other));
        }
        int boxWidth = 0;
        for (String line : lines) boxWidth = Math.max(boxWidth, mc.font.width(line));
        boxWidth += 24;
        int boxHeight = 12 + lines.size() * 12;
        int x = (screenWidth - boxWidth) / 2;
        int y = 12;
        g.fill(x, y, x + boxWidth, y + boxHeight, 0xD9101420);
        g.fill(x, y, x + 3, y + boxHeight, 0xFFFF648A);
        g.drawCenteredString(mc.font, Component.literal(lines.get(0)), screenWidth / 2, y + 5, 0xFFFF8FA8);
        for (int i = 1; i < lines.size(); i++) {
            g.drawCenteredString(mc.font, Component.literal(lines.get(i)), screenWidth / 2, y + 5 + i * 12, TEXT);
        }
    }

    /** Returns the observer's bearing relative to the local player's facing. */
    private static String getSixthSenseDirection(Player local, Player observer) {
        Vec3 forward = local.getViewVector(1.0F);
        Vec3 toObserver = observer.position().subtract(local.position());
        forward = new Vec3(forward.x, 0.0, forward.z).normalize();
        toObserver = new Vec3(toObserver.x, 0.0, toObserver.z).normalize();
        if (forward.lengthSqr() < 1.0E-6 || toObserver.lengthSqr() < 1.0E-6) return "рядом";

        double dot = forward.dot(toObserver);
        double cross = forward.x * toObserver.z - forward.z * toObserver.x;
        double angle = Math.toDegrees(Math.atan2(cross, dot));
        if (angle < -157.5) return "сзади";
        if (angle < -112.5) return "сзади-слева";
        if (angle < -67.5) return "слева";
        if (angle < -22.5) return "спереди-слева";
        if (angle < 22.5) return "спереди";
        if (angle < 67.5) return "спереди-справа";
        if (angle < 112.5) return "справа";
        if (angle < 157.5) return "сзади-справа";
        return "сзади";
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