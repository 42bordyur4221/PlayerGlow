package com.orevision;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Central registry for all user-facing OreVision modules. */
public final class OreVisionModuleManager {
    private static final List<OreVisionModule> MODULES = new ArrayList<>();
    private static boolean registered;

    private OreVisionModuleManager() {}

    public static synchronized void registerDefaults() {
        if (registered) return;
        MODULES.clear();
        MODULES.add(new OreVisionModule("combat", "Combat", "Боевые ассистенты и индивидуальные уровни интенсивности",\n            OreVisionModule.Category.COMBAT, () -> OreVisionCombat.killAura || OreVisionCombat.aimAssist || OreVisionCombat.autoClicker\n                || OreVisionCombat.autoShield || OreVisionCombat.autoTotem || OreVisionCombat.autoEat || OreVisionCombat.autoHeal,\n            value -> { OreVisionCombat.killAura = value; OreVisionCombat.aimAssist = value; OreVisionCombat.save(); }, null));\n        MODULES.add(new OreVisionModule("fullbright", "FullBright", "Максимальная яркость мира и пещер",
            OreVisionModule.Category.VISUALS, () -> OreVisionConfig.fullBrightEnabled,
            value -> OreVisionConfig.fullBrightEnabled = value, null));
        MODULES.add(new OreVisionModule("xray", "X-Ray", "Контуры выбранных руд сквозь блоки",
            OreVisionModule.Category.WORLD, () -> OreVisionConfig.xrayEnabled,
            value -> OreVisionConfig.xrayEnabled = value, OreVisionClient.TOGGLE_XRAY));
        MODULES.add(new OreVisionModule("player_esp", "ESP игроков", "Подсветка игроков и подписи",
            OreVisionModule.Category.VISUALS, () -> OreVisionConfig.playersEnabled,
            value -> OreVisionConfig.playersEnabled = value, OreVisionClient.TOGGLE_ESP));
        MODULES.add(new OreVisionModule("mob_esp", "ESP мобов", "Подсветка мирных, нейтральных и враждебных мобов",
            OreVisionModule.Category.VISUALS, () -> OreVisionConfig.mobsEnabled,
            value -> OreVisionConfig.mobsEnabled = value, null));
        MODULES.add(new OreVisionModule("tracers", "Tracers", "Линии от центра экрана к игрокам и мобам",
            OreVisionModule.Category.VISUALS, () -> OreVisionConfig.tracersEnabled,
            value -> OreVisionConfig.tracersEnabled = value, null));
        MODULES.add(new OreVisionModule("auto_miner", "AutoMiner", "Сам прокапывает проход к выбранным в X-Ray рудам",
            OreVisionModule.Category.PLAYER, () -> OreVisionConfig.autoMinerEnabled,
            value -> OreVisionConfig.autoMinerEnabled = value, null));
        MODULES.add(new OreVisionModule("sixth_sense", "Sixth Sense", "Предупреждение, если игрок смотрит на тебя",
            OreVisionModule.Category.VISUALS, () -> OreVisionConfig.sixthSenseEnabled,
            value -> OreVisionConfig.sixthSenseEnabled = value, null));
        MODULES.add(new OreVisionModule("freecam", "FreeCam", "Свободная камера: полёт без перемещения персонажа",
            OreVisionModule.Category.MOVEMENT, () -> OreVisionConfig.freecamEnabled,
            value -> OreVisionConfig.freecamEnabled = value, OreVisionClient.TOGGLE_FREECAM));
        MODULES.add(new OreVisionModule("flyhack", "FlyHack", "Свободный полёт персонажа с настройкой скорости",
            OreVisionModule.Category.MOVEMENT, () -> OreVisionConfig.flyHackEnabled,
            value -> OreVisionConfig.flyHackEnabled = value, OreVisionClient.TOGGLE_FLYHACK));
        MODULES.add(new OreVisionModule("coordinates_hud", "Координаты", "Координаты и направление игрока на экране",
            OreVisionModule.Category.HUD, () -> OreVisionConfig.coordinatesHudEnabled,
            value -> OreVisionConfig.coordinatesHudEnabled = value, null));
        MODULES.add(new OreVisionModule("armor_hud", "Броня HUD", "Состояние прочности надетой брони",
            OreVisionModule.Category.HUD, () -> OreVisionConfig.armorHudEnabled,
            value -> OreVisionConfig.armorHudEnabled = value, null));
        MODULES.add(new OreVisionModule("potion_hud", "Эффекты HUD", "Активные эффекты и оставшееся время",
            OreVisionModule.Category.HUD, () -> OreVisionConfig.potionHudEnabled,
            value -> OreVisionConfig.potionHudEnabled = value, null));
        registered = true;
    }

    public static List<OreVisionModule> all() {
        registerDefaults();
        return Collections.unmodifiableList(MODULES);
    }

    public static List<OreVisionModule> inCategory(OreVisionModule.Category category) {
        return all().stream().filter(module -> module.category() == category).toList();
    }

    public static Optional<OreVisionModule> find(String id) {
        return all().stream().filter(module -> module.id().equals(id)).findFirst();
    }

    public static void toggle(String id) {
        find(id).ifPresent(OreVisionModule::toggle);
    }

    public static void setEnabled(String id, boolean enabled) {
        find(id).ifPresent(module -> module.setEnabled(enabled));
    }
}
