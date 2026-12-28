package com.orevision;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
    modid = OreVision.MOD_ID,
    bus = EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public class OreVisionClient {

    public static final KeyMapping OPEN_MENU = new KeyMapping(
        "key.orevision.open_menu",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_HOME,
        "key.categories.orevision"
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MENU);
    }

    @EventBusSubscriber(
        modid = OreVision.MOD_ID,
        value = Dist.CLIENT
    )
    public static class ClientEvents {

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (OPEN_MENU.consumeClick()) {
                Minecraft mc = Minecraft.getInstance();

                if (mc.player != null) {
                    mc.player.displayClientMessage(
                        Component.literal("OreVision: меню скоро появится!"),
                        true
                    );
                }
            }
        }
    }
}
