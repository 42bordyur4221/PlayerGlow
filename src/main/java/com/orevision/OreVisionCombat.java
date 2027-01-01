package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.Comparator;
import java.util.Properties;
import java.nio.file.Files;
import java.nio.file.Path;

@EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
public final class OreVisionCombat {
    private static final Path FILE = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("provision-combat.properties");
    public static boolean combatEnabled = true;
    public static boolean killAura, aimAssist, autoClicker, autoShield, autoTotem, autoEat, autoHeal, targetHud, mobPriority;
    public static boolean targetPlayers = true, targetHostileMobs = true, targetNeutralMobs;
    public static int killAuraLevel = 3, aimAssistLevel = 2, autoClickerLevel = 3, autoShieldLevel = 3;
    public static int autoTotemLevel = 3, autoEatLevel = 2, autoHealLevel = 2, targetHudLevel = 2, mobPriorityLevel = 3;
    public static int globalPreset = 3;
    private static boolean loaded;
    private static boolean forcedUse;
    private static int restoreSelected = -1;
    private static int lastTotemSwapTick = -100;
    private static int ticks;

    private OreVisionCombat() {}

    public static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) { p.load(reader); }
            catch (Exception e) { System.err.println("[PROVision] Combat config load failed: " + e.getMessage()); }
        }
        combatEnabled = bool(p, "combatEnabled", true);
        killAura = bool(p, "killAura", false); aimAssist = bool(p, "aimAssist", false);
        autoClicker = bool(p, "autoClicker", false); autoShield = bool(p, "autoShield", false);
        autoTotem = bool(p, "autoTotem", false); autoEat = bool(p, "autoEat", false);
        autoHeal = bool(p, "autoHeal", false); targetHud = bool(p, "targetHud", true);
        mobPriority = bool(p, "mobPriority", true);
        targetPlayers = bool(p, "targetPlayers", true); targetHostileMobs = bool(p, "targetHostileMobs", true);
        targetNeutralMobs = bool(p, "targetNeutralMobs", false);
        killAuraLevel = level(p, "killAuraLevel", 3); aimAssistLevel = level(p, "aimAssistLevel", 2);
        autoClickerLevel = level(p, "autoClickerLevel", 3); autoShieldLevel = level(p, "autoShieldLevel", 3);
        autoTotemLevel = level(p, "autoTotemLevel", 3); autoEatLevel = level(p, "autoEatLevel", 2);
        autoHealLevel = level(p, "autoHealLevel", 2); targetHudLevel = level(p, "targetHudLevel", 2);
        mobPriorityLevel = level(p, "mobPriorityLevel", 3); globalPreset = level(p, "globalPreset", 3);
    }

    private static boolean bool(Properties p, String key, boolean fallback) { return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback))); }
    private static int level(Properties p, String key, int fallback) {
        try { return Mth.clamp(Integer.parseInt(p.getProperty(key, Integer.toString(fallback))), 1, 5); }
        catch (NumberFormatException e) { return fallback; }
    }

    public static void save() {
        load();
        Properties p = new Properties();
        p.setProperty("combatEnabled", Boolean.toString(combatEnabled));
        p.setProperty("killAura", Boolean.toString(killAura)); p.setProperty("aimAssist", Boolean.toString(aimAssist));
        p.setProperty("autoClicker", Boolean.toString(autoClicker)); p.setProperty("autoShield", Boolean.toString(autoShield));
        p.setProperty("autoTotem", Boolean.toString(autoTotem)); p.setProperty("autoEat", Boolean.toString(autoEat));
        p.setProperty("autoHeal", Boolean.toString(autoHeal)); p.setProperty("targetHud", Boolean.toString(targetHud));
        p.setProperty("mobPriority", Boolean.toString(mobPriority));
        p.setProperty("targetPlayers", Boolean.toString(targetPlayers)); p.setProperty("targetHostileMobs", Boolean.toString(targetHostileMobs));
        p.setProperty("targetNeutralMobs", Boolean.toString(targetNeutralMobs));
        p.setProperty("killAuraLevel", Integer.toString(killAuraLevel)); p.setProperty("aimAssistLevel", Integer.toString(aimAssistLevel));
        p.setProperty("autoClickerLevel", Integer.toString(autoClickerLevel)); p.setProperty("autoShieldLevel", Integer.toString(autoShieldLevel));
        p.setProperty("autoTotemLevel", Integer.toString(autoTotemLevel)); p.setProperty("autoEatLevel", Integer.toString(autoEatLevel));
        p.setProperty("autoHealLevel", Integer.toString(autoHealLevel)); p.setProperty("targetHudLevel", Integer.toString(targetHudLevel));
        p.setProperty("mobPriorityLevel", Integer.toString(mobPriorityLevel)); p.setProperty("globalPreset", Integer.toString(globalPreset));
        try {
            Files.createDirectories(FILE.getParent());
            try (var writer = Files.newBufferedWriter(FILE)) { p.store(writer, "PROVision Combat settings"); }
        } catch (Exception e) { System.err.println("[PROVision] Combat config save failed: " + e.getMessage()); }
    }

    public static void applyPreset(int level) {
        globalPreset = Mth.clamp(level, 1, 5);
        killAuraLevel = aimAssistLevel = autoClickerLevel = autoShieldLevel = autoTotemLevel =
            autoEatLevel = autoHealLevel = targetHudLevel = mobPriorityLevel = globalPreset;
        save();
    }

    public static String levelName(int level) {
        return switch (level) {
            case 1 -> "Минимальный"; case 2 -> "Слабый"; case 3 -> "Средний";
            case 4 -> "Сильный"; default -> "Экстремальный";
        };
    }

    public static void tick(Minecraft mc) {
        load();
        ticks++;
        if (!combatEnabled || mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            releaseUse(mc); return;
        }
        Player self = mc.player;
        LivingEntity target = findTarget(mc, killAura ? (killAuraLevel == 5 ? 4.5 : 2.0 + killAuraLevel * 0.2) : (aimAssist ? 8.0 : 4.5));
        if (aimAssist && target != null) aimAt(self, target, aimAssistLevel);
        boolean extremeCriticalOnly = killAura && killAuraLevel == 5;
        boolean criticalReady = self.fallDistance > 0.0F && !self.onGround()
            && !self.isInWater() && !self.onClimbable() && !self.isPassenger()
            && !self.isSprinting() && !self.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
        if (killAura && target != null && self.getAttackStrengthScale(0.0F) >= 0.9F
            && (!extremeCriticalOnly || criticalReady)) {
            mc.gameMode.attack(self, target);
            self.swing(InteractionHand.MAIN_HAND);
        } else if (autoClicker && mc.options.keyAttack.isDown() && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
            && hit.getEntity() instanceof LivingEntity living && living.isAlive() && isAllowedTarget(living)
            && self.distanceTo(living) <= 4.5 && self.getAttackStrengthScale(0.0F) >= 0.9F
            && ticks % Math.max(1, 7 - autoClickerLevel) == 0) {
            mc.gameMode.attack(self, living); self.swing(InteractionHand.MAIN_HAND);
        }
        boolean threat = mc.level.getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(4.0 + autoShieldLevel))
            .stream().anyMatch(e -> e != self && e.isAlive() && (e instanceof Monster || e instanceof Player));
        boolean shield = autoShield && threat && (self.getOffhandItem().is(Items.SHIELD) || self.getMainHandItem().is(Items.SHIELD));
        int foodSlot = autoEat && self.getFoodData().getFoodLevel() <= 12 + autoEatLevel ? findHotbarItem(self, Items.COOKED_BEEF) : -1;
        int healSlot = autoHeal && self.getHealth() <= self.getMaxHealth() * (0.30F + autoHealLevel * 0.06F)
            ? findHotbarItem(self, Items.GOLDEN_APPLE) : -1;
        if (self.isUsingItem()) {
            // Keep holding use while the selected food or shield is being used.
        } else if (healSlot >= 0) setUseKey(mc, healSlot);
        else if (foodSlot >= 0) setUseKey(mc, foodSlot);
        else if (shield) {
            if (!self.isUsingItem()) mc.gameMode.useItem(self, self.getOffhandItem().is(Items.SHIELD) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            mc.options.keyUse.setDown(true); forcedUse = true;
        }
        else releaseUse(mc);
        if (autoTotem && self.getOffhandItem().isEmpty() && ticks - lastTotemSwapTick > Math.max(5, 25 - autoTotemLevel * 4)) equipTotem(mc);
    }

    private static void releaseUse(Minecraft mc) {
        if (forcedUse && mc.options != null) {
            mc.options.keyUse.setDown(false);
            if (mc.player != null && mc.player.isUsingItem() && mc.gameMode != null) mc.gameMode.releaseUsingItem(mc.player);
            forcedUse = false;
            if (restoreSelected >= 0 && mc.player != null) mc.player.getInventory().selected = restoreSelected;
            restoreSelected = -1;
        }
    }

    private static void setUseKey(Minecraft mc, int slot) {
        if (mc.player == null || slot < 0) return;
        if (!forcedUse) restoreSelected = mc.player.getInventory().selected;
        mc.player.getInventory().selected = slot;
        if (!mc.player.isUsingItem() && mc.gameMode != null) mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        mc.options.keyUse.setDown(true);
        forcedUse = true;
    }

    private static int findHotbarItem(Player player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < 9; i++) if (player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private static void equipTotem(Minecraft mc) {
        Player p = mc.player;
        // Player inventory menu uses slot 45 for the offhand (40 is hotbar slot 4).
        // Search main inventory and hotbar; skip armor, crafting and offhand slots.
        for (Slot slot : p.inventoryMenu.slots) {
            int inventorySlot = slot.index;
            if (inventorySlot < 9 || inventorySlot > 44 || !slot.getItem().is(Items.TOTEM_OF_UNDYING)) continue;
            int id = p.inventoryMenu.containerId;
            mc.gameMode.handleInventoryMouseClick(id, inventorySlot, 0, ClickType.PICKUP, p);
            mc.gameMode.handleInventoryMouseClick(id, 45, 0, ClickType.PICKUP, p);
            mc.gameMode.handleInventoryMouseClick(id, inventorySlot, 0, ClickType.PICKUP, p);
            lastTotemSwapTick = ticks;
            return;
        }
    }

    private static LivingEntity findTarget(Minecraft mc, double range) {
        Player self = mc.player;
        return mc.level.getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(range),
            e -> e != self && e.isAlive() && !e.isSpectator() && e.isPickable() && self.distanceTo(e) <= range
                && self.hasLineOfSight(e) && isAllowedTarget(e))
            .stream().min(Comparator.comparingDouble((LivingEntity e) ->
                self.distanceToSqr(e) + (mobPriority ? priority(e) * mobPriorityLevel * 5.0 : 0.0))).orElse(null);
    }

    private static boolean isAllowedTarget(LivingEntity e) {
        if (e instanceof Player) return targetPlayers;
        if (e instanceof Monster) return targetHostileMobs;
        return targetNeutralMobs && e instanceof net.minecraft.world.entity.Mob;
    }

    private static int priority(LivingEntity e) {
        if (e instanceof Player) return 0;
        if (e instanceof Monster) return 1;
        return 2;
    }

    private static void aimAt(Player self, LivingEntity target, int level) {
        double dx = target.getX() - self.getX();
        double dz = target.getZ() - self.getZ();
        double dy = target.getEyeY() - self.getEyeY();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float wantedYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float wantedPitch = (float)-Math.toDegrees(Math.atan2(dy, horizontal));
        // Lower response factors and per-tick angular caps make camera correction smoother.
        int step = Mth.clamp(level, 1, 5);
        float factor = new float[]{0.0F, 0.045F, 0.075F, 0.12F, 0.19F, 0.28F}[step];
        float maxYawStep = new float[]{0.0F, 1.4F, 2.5F, 4.5F, 8.0F, 13.0F}[step];
        float maxPitchStep = new float[]{0.0F, 1.0F, 1.8F, 3.2F, 5.5F, 9.0F}[step];
        float yawDelta = Mth.wrapDegrees(wantedYaw - self.getYRot()) * factor;
        float pitchDelta = Mth.wrapDegrees(wantedPitch - self.getXRot()) * factor;
        self.setYRot(self.getYRot() + Mth.clamp(yawDelta, -maxYawStep, maxYawStep));
        self.setXRot(Mth.clamp(self.getXRot() + Mth.clamp(pitchDelta, -maxPitchStep, maxPitchStep), -90.0F, 90.0F));
        self.setYHeadRot(self.getYRot());
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!combatEnabled || !targetHud || mc.player == null || mc.level == null || mc.screen != null) return;
        LivingEntity target = findTarget(mc, 8.0);
        if (target == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = 12, y = 92, w = 130 + targetHudLevel * 10, h = 38 + targetHudLevel * 2;
        OreVisionGlass.card(g, x, y, w, h, 0xE91B1D28, true);
        g.drawString(mc.font, target.getName(), x + 9, y + 7, 0xFFF3F1FF, false);
        g.drawString(mc.font, String.format(java.util.Locale.ROOT, "%.1f HP  •  %.1f m", target.getHealth(), mc.player.distanceTo(target)),
            x + 9, y + 22, 0xFFBEB5E8, false);
        int barW = Math.max(1, Math.round((w - 18) * target.getHealth() / Math.max(1.0F, target.getMaxHealth())));
        g.fill(x + 9, y + 35, x + w - 9, y + 38, 0xFF44404F);
        g.fill(x + 9, y + 35, x + 9 + barW, y + 38, 0xFF9B8CFF);
    }
}
