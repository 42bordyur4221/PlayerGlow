package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Hotkeys managed by OreVision itself; only the menu key is registered in Minecraft Controls. */
public final class OreVisionHotkeys {
    private static boolean xrayDown, espDown, freecamDown, flyhackDown;
    private OreVisionHotkeys() {}

    public static int code(String id) {
        return switch (id) {
            case "xray" -> OreVisionConfig.keyXray;
            case "player_esp" -> OreVisionConfig.keyEsp;
            case "freecam" -> OreVisionConfig.keyFreecam;
            case "flyhack" -> OreVisionConfig.keyFlyhack;
            default -> GLFW_KEY_UNKNOWN;
        };
    }
    private static final int GLFW_KEY_UNKNOWN = -1;

    public static boolean mouse(String id) {
        return switch (id) {
            case "xray" -> OreVisionConfig.keyXrayType == 1;
            case "player_esp" -> OreVisionConfig.keyEspType == 1;
            case "freecam" -> OreVisionConfig.keyFreecamType == 1;
            case "flyhack" -> OreVisionConfig.keyFlyhackType == 1;
            default -> false;
        };
    }

    public static void set(String id, int code, boolean isMouse) {
        switch (id) {
            case "xray" -> { OreVisionConfig.keyXray = code; OreVisionConfig.keyXrayType = isMouse ? 1 : 0; }
            case "player_esp" -> { OreVisionConfig.keyEsp = code; OreVisionConfig.keyEspType = isMouse ? 1 : 0; }
            case "freecam" -> { OreVisionConfig.keyFreecam = code; OreVisionConfig.keyFreecamType = isMouse ? 1 : 0; }
            case "flyhack" -> { OreVisionConfig.keyFlyhack = code; OreVisionConfig.keyFlyhackType = isMouse ? 1 : 0; }
        }
        OreVisionConfig.save();
    }

    public static void reset(String id) {
        switch (id) {
            case "xray" -> set(id, 5, true);
            case "player_esp" -> set(id, 4, true);
            case "freecam" -> set(id, GLFW.GLFW_KEY_G, false);
            case "flyhack" -> set(id, GLFW.GLFW_KEY_V, false);
        }
    }

    public static String displayName(String id) {
        int value = code(id);
        InputConstants.Key key = mouse(id)
            ? InputConstants.Type.MOUSE.getOrCreate(value)
            : InputConstants.getKey(value, 0);
        return key.getDisplayName().getString();
    }

    private static boolean down(Minecraft mc, String id) {
        if (mc.getWindow() == null) return false;
        long window = mc.getWindow().getWindow();
        int value = code(id);
        if (mouse(id)) return GLFW.glfwGetMouseButton(window, value) == GLFW.GLFW_PRESS;
        return value >= 0 && GLFW.glfwGetKey(window, value) == GLFW.GLFW_PRESS;
    }

    private static boolean pressed(Minecraft mc, String id, boolean wasDown) {
        boolean now = down(mc, id);
        return now && !wasDown;
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.screen != null) {
            xrayDown = down(mc, "xray");
            espDown = down(mc, "player_esp");
            freecamDown = down(mc, "freecam");
            flyhackDown = down(mc, "flyhack");
            return;
        }
        if (pressed(mc, "xray", xrayDown)) OreVisionModuleManager.toggle("xray");
        if (pressed(mc, "player_esp", espDown)) OreVisionModuleManager.toggle("player_esp");
        if (pressed(mc, "freecam", freecamDown)) OreVisionModuleManager.toggle("freecam");
        if (pressed(mc, "flyhack", flyhackDown)) OreVisionModuleManager.toggle("flyhack");
        xrayDown = down(mc, "xray");
        espDown = down(mc, "player_esp");
        freecamDown = down(mc, "freecam");
        flyhackDown = down(mc, "flyhack");
    }
}