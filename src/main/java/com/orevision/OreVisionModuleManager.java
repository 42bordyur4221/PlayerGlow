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
