package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Client-side detached camera with interpolated movement and a short return transition. */
public final class OreVisionFreeCam {
    private static ArmorStand camera;
    private static Entity previousCamera;
    private static boolean active;
    private static boolean returning;
    private static int returnTicksRemaining;
    private static final int RETURN_TICKS = 8;
    private static final double BOOST_MULTIPLIER = 3.0;

    private OreVisionFreeCam() {}

    public static boolean isActive() { return active; }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            stop(mc);
            return;
        }

        boolean requested = OreVisionConfig.freecamEnabled;
        if (requested && !active) start(mc);
        if (!requested && active && !returning) beginReturn();

        if (!active || camera == null) return;

        // Preserve the previous position so Minecraft can interpolate camera movement
        // smoothly between client ticks instead of snapping in 20 discrete steps per second.
        camera.xo = camera.getX();
        camera.yo = camera.getY();
        camera.zo = camera.getZ();

        camera.setYRot(mc.player.getYRot());
        camera.setXRot(mc.player.getXRot());

        if (returning) {
            Vec3 target = mc.player.getEyePosition().add(0, -camera.getEyeHeight(), 0);
            double blend = 1.0 / Math.max(1, returnTicksRemaining);
            Vec3 next = camera.position().lerp(target, blend);
            camera.setPos(next.x, next.y, next.z);
            returnTicksRemaining--;
            if (returnTicksRemaining <= 0) stop(mc);
            return;
        }

        float yaw = camera.getYRot() * ((float)Math.PI / 180.0F);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 movement = Vec3.ZERO;

        if (mc.options.keyUp.isDown()) movement = movement.add(forward);
        if (mc.options.keyDown.isDown()) movement = movement.subtract(forward);
        if (mc.options.keyRight.isDown()) movement = movement.add(right);
        if (mc.options.keyLeft.isDown()) movement = movement.subtract(right);
        if (mc.options.keyJump.isDown()) movement = movement.add(0, 1, 0);
        if (mc.options.keyShift.isDown()) movement = movement.add(0, -1, 0);

        if (movement.lengthSqr() > 0) {
            double speed = OreVisionConfig.freecamSpeed;
            // Uses Minecraft's sprint binding (Ctrl by default), so custom keybinds work too.
            if (mc.options.keySprint.isDown()) speed *= BOOST_MULTIPLIER;
            movement = movement.normalize().scale(speed);
            camera.setPos(camera.getX() + movement.x, camera.getY() + movement.y, camera.getZ() + movement.z);
        }
    }

    private static void beginReturn() {
        returning = true;
        returnTicksRemaining = RETURN_TICKS;
    }

    private static void start(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;

        ArmorStand detached = EntityType.ARMOR_STAND.create(mc.level);
        if (detached == null) {
            OreVisionConfig.freecamEnabled = false;
            OreVisionConfig.save();
            return;
        }

        Vec3 playerEye = mc.player.getEyePosition();
        double cameraY = playerEye.y - detached.getEyeHeight();
        detached.setPos(mc.player.getX(), cameraY, mc.player.getZ());
        detached.setYRot(mc.player.getYRot());
        detached.setXRot(mc.player.getXRot());
        detached.xo = detached.getX();
        detached.yo = detached.getY();
        detached.zo = detached.getZ();
        detached.yRotO = detached.getYRot();
        detached.xRotO = detached.getXRot();
        detached.setInvisible(true);
        detached.setNoGravity(true);
        detached.setSilent(true);

        previousCamera = mc.getCameraEntity();
        camera = detached;
        returning = false;
        returnTicksRemaining = 0;
        mc.setCameraEntity(camera);
        active = true;
    }

    public static void stop(Minecraft mc) {
        if (active) {
            if (mc.getCameraEntity() == camera && previousCamera != null) {
                mc.setCameraEntity(previousCamera);
            }
            if (camera != null) camera.discard();
        }
        camera = null;
        previousCamera = null;
        active = false;
        returning = false;
        returnTicksRemaining = 0;
    }
}
