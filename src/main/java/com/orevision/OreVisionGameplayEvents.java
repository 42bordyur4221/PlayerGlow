package com.orevision;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** Handles fall damage on the logical server, including singleplayer's integrated server. */
@EventBusSubscriber(modid = OreVision.MOD_ID)
public final class OreVisionGameplayEvents {
    private OreVisionGameplayEvents() {}

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player && OreVisionFlyHack.cancelFallDamage()) {
            event.setCanceled(true);
        }
    }
}
