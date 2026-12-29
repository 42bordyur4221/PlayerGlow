package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Client-side flight controller. Server rules may reject or correct movement in multiplayer. */
public final class OreVisionFlyHack {
    private static volatile boolean active;
    private static boolean previousNoGravity;
    private static volatile boolean suppressFallDamageUntilGround;

    private OreVisionFlyHack() {}

    public static boolean isActive() { return active; }

    /** Shared with the integrated server's fall event handler in singleplayer. */
    public static boolean cancelFallDamage() {
        if (!active && !suppressFallDamageUntilGround) return false;
        if (!active) suppressFallDamageUntilGround = false;
        return true;
    }

    public static void tick(Minecraft mc) {
        Player player = mc.player;
        if (player == null || mc.level == null) {
            restore(mc);
            suppressFallDamageUntilGround = false;
            return;
        }

        if (suppressFallDamageUntilGround) {
            player.fallDistance = 0;
            if (player.onGround()) suppressFallDamageUntilGround = false;
        }

        boolean requested = OreVisionConfig.flyHackEnabled;
        if (requested && !active) {
            previousNoGravity = player.isNoGravity();
            player.setNoGravity(true);
            active = true;
        } else if (!requested && active) {
            restore(mc);
            return;
        }
        if (!active) return;

        float yaw = player.getYRot() * ((float)Math.PI / 180.0F);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 movement = Vec3.ZERO;
        if (mc.options.keyUp.isDown()) movement = movement.add(forward);
        if (mc.options.keyDown.isDown()) movement = movement.subtract(forward);
        if (mc.options.keyRight.isDown()) movement = movement.add(right);
        if (mc.options.keyLeft.isDown()) movement = movement.subtract(right);
        if (mc.options.keyJump.isDown()) movement = movement.add(0, 1, 0);
        if (mc.options.keyShift.isDown()) movement = movement.add(0, -1, 0);
        if (movement.lengthSqr() > 0) movement = movement.normalize().scale(OreVisionConfig.flyHackSpeed);

        player.setDeltaMovement(movement);
        player.fallDistance = 0;
        player.setOnGround(false);
    }

    public static void restore(Minecraft mc) {
        if (!active) return;
        if (mc.player != null) {
            mc.player.setNoGravity(previousNoGravity);
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            mc.player.fallDistance = 0;
            // Keep fall distance cleared until the player has safely touched the ground.
            suppressFallDamageUntilGround = true;
        }
        active = false;
    }
}
