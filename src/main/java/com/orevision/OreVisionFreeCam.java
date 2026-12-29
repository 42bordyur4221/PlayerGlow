package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Client-side detached camera. The real player is not moved by camera translation. */
public final class OreVisionFreeCam {
    private static ArmorStand camera;
    private static Entity previousCamera;
    private static boolean active;

    private OreVisionFreeCam() {}

    public static boolean isActive() { return active; }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            stop(mc);
            return;
        }

        boolean requested = OreVisionConfig.freecamEnabled;
        if (requested && !active) start(mc);
        if (!requested && active) stop(mc);
        if (!active || camera == null) return;

        // Mouse input is applied to the player by Minecraft. Mirror its view angles
        // onto the detached camera so looking around works while camera movement stays independent.
        camera.setYRot(mc.player.getYRot());
        camera.setXRot(mc.player.getXRot());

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
            movement = movement.normalize().scale(OreVisionConfig.freecamSpeed);
            camera.setPos(camera.getX() + movement.x, camera.getY() + movement.y, camera.getZ() + movement.z);
        }

        // Disable positional and rotational interpolation for this detached view entity.
        camera.xo = camera.getX();
        camera.yo = camera.getY();
        camera.zo = camera.getZ();
        camera.yRotO = camera.getYRot();
        camera.xRotO = camera.getXRot();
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
    }
}
