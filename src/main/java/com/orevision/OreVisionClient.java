package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = OreVision.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class OreVisionClient {
    public static final KeyMapping OPEN_MENU = new KeyMapping(
        "key.orevision.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_HOME, "key.categories.orevision"
    );
    public static final KeyMapping TOGGLE_XRAY = new KeyMapping(
        "key.orevision.toggle_xray", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_5, "key.categories.orevision"
    );
    public static final KeyMapping TOGGLE_ESP = new KeyMapping(
        "key.orevision.toggle_esp", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_4, "key.categories.orevision"
    );
    public static final KeyMapping TOGGLE_FREECAM = new KeyMapping(
        "key.orevision.toggle_freecam", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.orevision"
    );
    public static final KeyMapping TOGGLE_FLYHACK = new KeyMapping(
        "key.orevision.toggle_flyhack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.orevision"
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MENU);
        event.register(TOGGLE_XRAY);
        event.register(TOGGLE_ESP);
        event.register(TOGGLE_FREECAM);
        event.register(TOGGLE_FLYHACK);
        OreVisionModuleManager.registerDefaults();
    }

    @EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
    public static class ClientEvents {
        /**
         * Apply the live mouse view angles at render time instead of waiting for the
         * 20 TPS client tick. This prevents FreeCam look input from appearing stepped.
         */
        @SubscribeEvent
        public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
            Minecraft mc = Minecraft.getInstance();
            if (OreVisionFreeCam.isActive() && mc.player != null) {
                event.setYaw(mc.player.getYRot());
                event.setPitch(mc.player.getXRot());
            }
        }

        /**
         * Some third-person animation mods can leave the local player's head model
         * hidden after a detached camera was used. Restore only the base head part
         * after rendering; leave the hat layer and all other animation parts untouched.
         */
        @SubscribeEvent
        public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || event.getEntity() != mc.player) return;
            if (event.getRenderer().getModel() instanceof PlayerModel<?> model) {
                model.head.visible = true;
            }
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            OreVisionFreeCam.tick(mc);
            OreVisionFlyHack.tick(mc);
            while (OPEN_MENU.consumeClick()) {
                if (mc.player != null) mc.setScreen(new OreVisionScreen(mc.screen));
            }
            if (mc.player == null || mc.screen != null) return;
            while (TOGGLE_XRAY.consumeClick()) {
                OreVisionModuleManager.toggle("xray");
            }
            while (TOGGLE_ESP.consumeClick()) {
                OreVisionModuleManager.toggle("player_esp");
            }
            while (TOGGLE_FREECAM.consumeClick()) {
                OreVisionModuleManager.toggle("freecam");
            }
            while (TOGGLE_FLYHACK.consumeClick()) {
                OreVisionModuleManager.toggle("flyhack");
            }
        }
    }
}