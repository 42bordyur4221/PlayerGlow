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
    }

    private static void drawCoordinates(GuiGraphics g, Minecraft mc) {
        var player = mc.player;
        String coords = String.format(Locale.ROOT, "XYZ  %.1f  /  %.1f  /  %.1f", player.getX(), player.getY(), player.getZ());
        String facing = "Направление: " + player.getDirection().getName().toUpperCase(Locale.ROOT);
        int w = Math.max(mc.font.width(coords), mc.font.width(facing)) + 16;
        g.fill(7, 7, 7 + w, 39, PANEL);
        g.fill(7, 7, 9, 39, 0xFF35C8F4);
        g.drawString(mc.font, Component.literal(coords), 14, 12, TEXT, true);
        g.drawString(mc.font, Component.literal(facing), 14, 25, MUTED, true);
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
        int y = height - boxHeight - 8;
        int boxWidth = 0;
        for (String line : lines) boxWidth = Math.max(boxWidth, mc.font.width(line));
        g.fill(7, y, boxWidth + 23, height - 8, PANEL);
        g.fill(7, y, 9, height - 8, 0xFF35C8F4);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, Component.literal(lines.get(i)), 14, y + 5 + i * 12, TEXT, true);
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
        int x = screenWidth - maxWidth - 23;
        g.fill(x, 7, screenWidth - 7, 17 + lines.size() * 12, PANEL);
        g.fill(x, 7, x + 2, 17 + lines.size() * 12, 0xFF35C8F4);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, Component.literal(lines.get(i)), x + 8, 12 + i * 12, TEXT, true);
    }
}