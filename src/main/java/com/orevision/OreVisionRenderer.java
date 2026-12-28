package com.orevision;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;

@EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
public final class OreVisionRenderer {
    private record OreEntry(BlockPos pos, int oreIndex) {}
    private static List<OreEntry> ORE_POSITIONS = new ArrayList<>();
    private static List<OreEntry> SCANNING_ORES = new ArrayList<>();
    private static final BlockPos.MutableBlockPos SCAN_CURSOR = new BlockPos.MutableBlockPos();
    private static int scanX, scanZ, scanY, scanMinY, scanMaxY, scanRange;
    private static int scanCenterChunkX = Integer.MIN_VALUE, scanCenterChunkZ = Integer.MIN_VALUE;
    private static boolean scanInProgress;
    private static long lastCompletedScanTick = -1200;
    private static final int SCAN_BUDGET_PER_FRAME = 8192;
    private record LabelTarget(LivingEntity entity, int color) {}
    private OreVisionRenderer() {}

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || event.getPoseStack() == null) return;
        if (!OreVisionConfig.xrayEnabled && !OreVisionConfig.playersEnabled && !OreVisionConfig.mobsEnabled && !OreVisionConfig.tracersEnabled) return;

        long tick = mc.level.getGameTime();
        if (OreVisionConfig.xrayEnabled) {
            int chunkX = mc.player.chunkPosition().x;
            int chunkZ = mc.player.chunkPosition().z;
            if (!scanInProgress && (chunkX != scanCenterChunkX || chunkZ != scanCenterChunkZ
                    || scanRange != OreVisionConfig.oreRange || tick - lastCompletedScanTick >= 1200)) {
                beginOreScan(mc, chunkX, chunkZ);
            }
            if (scanInProgress) advanceOreScan(mc, SCAN_BUDGET_PER_FRAME);
        }

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        RenderType type = createThroughWallsLines(OreVisionConfig.outlineWidth);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(type);

        if (OreVisionConfig.xrayEnabled) {
            for (OreEntry entry : ORE_POSITIONS) {
                int ore = entry.oreIndex();
                if (!OreVisionConfig.oreEnabled[ore]) continue;
                int color = OreVisionConfig.oreColors[ore];
                LevelRenderer.renderLineBox(pose, lines, new AABB(entry.pos()).inflate(0.002),
                    red(color), green(color), blue(color), 1.0F);
            }
        }

        List<LabelTarget> labelTargets = new ArrayList<>();
        if (OreVisionConfig.playersEnabled) {
            for (Player target : mc.level.players()) {
                if (target == mc.player || !target.isAlive()) continue;
                double distance = mc.player.distanceTo(target);
                if (distance > OreVisionConfig.espRange) continue;
                int color = OreVisionConfig.playerEspColor;
                LevelRenderer.renderLineBox(pose, lines, target.getBoundingBox().inflate(0.04),
                    red(color), green(color), blue(color), 1.0F);
                labelTargets.add(new LabelTarget(target, color));
            }
        }

        if (OreVisionConfig.mobsEnabled) {
            AABB searchArea = mc.player.getBoundingBox().inflate(OreVisionConfig.espRange);
            for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class, searchArea,
                    entity -> entity.isAlive() && !(entity instanceof Player))) {
                double distance = mc.player.distanceTo(target);
                if (distance > OreVisionConfig.espRange) continue;
                int color;
                if (target instanceof Enemy) {
                    if (!OreVisionConfig.hostileMobsEspEnabled) continue;
                    color = OreVisionConfig.hostileMobsEspColor;
                } else if (target instanceof NeutralMob) {
                    if (!OreVisionConfig.neutralMobsEspEnabled) continue;
                    color = OreVisionConfig.neutralMobsEspColor;
                } else {
                    if (!OreVisionConfig.passiveMobsEspEnabled) continue;
                    color = OreVisionConfig.passiveMobsEspColor;
                }
                LevelRenderer.renderLineBox(pose, lines, target.getBoundingBox().inflate(0.04),
                    red(color), green(color), blue(color), 1.0F);
                labelTargets.add(new LabelTarget(target, color));
            }
        }

        // Finish ESP/X-Ray geometry before switching the shared BufferSource to tracer ribbons.
        buffers.endBatch(type);

        if (OreVisionConfig.tracersEnabled) {
            RenderType tracerType = createTracerRibbon();
            VertexConsumer tracerLines = buffers.getBuffer(tracerType);
            // Draw tracers as camera-facing colored ribbons instead of GL_LINES.
            // This avoids driver/shader line-width inconsistencies and keeps them visible
            // even when the camera or player is moving.
            float tracerPartial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            org.joml.Vector3f look = event.getCamera().getLookVector();
            Vec3 view = new Vec3(look.x(), look.y(), look.z());
            AABB tracerArea = mc.player.getBoundingBox().inflate(OreVisionConfig.espRange);
            for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class, tracerArea,
                    entity -> entity.isAlive() && entity != mc.player
                            && mc.player.distanceTo(entity) <= OreVisionConfig.espRange)) {
                int color;
                if (target instanceof Player) {
                    color = OreVisionConfig.playerEspColor;
                } else if (target instanceof Enemy) {
                    color = OreVisionConfig.hostileMobsEspColor;
                } else if (target instanceof NeutralMob) {
                    color = OreVisionConfig.neutralMobsEspColor;
                } else {
                    color = OreVisionConfig.passiveMobsEspColor;
                }

                // Anchor the visible start just in front of the camera on its exact forward axis.
                // Every point on this axis projects to the screen center (crosshair), unlike
                // using a world-space offset that can drift when camera-bob/shake is active.
                Vec3 start = camera.add(view.scale(0.35));
                Vec3 end = target.getPosition(tracerPartial).add(0.0, target.getBbHeight() * 0.5, 0.0);
                Vec3 direction = end.subtract(start);
                if (direction.lengthSqr() < 1.0E-5) continue;
                Vec3 side = direction.cross(view).normalize().scale(0.0035);
                if (side.lengthSqr() < 1.0E-6) {
                    side = direction.cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(0.004);
                }
                if (side.lengthSqr() < 1.0E-6) continue;

                Vec3 a = start.subtract(side);
                Vec3 b = start.add(side);
                Vec3 c = end.add(side);
                Vec3 d = end.subtract(side);
                addRibbonVertex(tracerLines, pose, a, color);
                addRibbonVertex(tracerLines, pose, b, color);
                addRibbonVertex(tracerLines, pose, c, color);
                addRibbonVertex(tracerLines, pose, d, color);
            }
        }

        if (OreVisionConfig.tracersEnabled) buffers.endBatch();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (LabelTarget entry : labelTargets) {
            LivingEntity target = entry.entity();
            renderEspLabel(mc, pose, buffers, target, camera, partialTick,
                mc.player.distanceTo(target), entry.color());
        }
        buffers.endBatch();
        pose.popPose();
    }

    private static void renderEspLabel(Minecraft mc, PoseStack pose, MultiBufferSource buffers,
                                       LivingEntity target, Vec3 camera, float partialTick, double distance, int color) {
        if (!OreVisionConfig.espShowNames && !OreVisionConfig.espShowDistance) return;

        StringBuilder label = new StringBuilder();
        if (OreVisionConfig.espShowNames) label.append(target.getName().getString());
        if (OreVisionConfig.espShowDistance) {
            if (!label.isEmpty()) label.append(" §7• ");
            label.append(String.format(Locale.ROOT, "%.0fm", distance));
        }

        Vec3 position = target.getPosition(partialTick);
        pose.pushPose();
        // The parent pose is already translated by -camera, so use world coordinates here.
        pose.translate(position.x, position.y + target.getBbHeight() + 0.35, position.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);
        String text = label.toString();
        mc.font.drawInBatch(Component.literal(text), -mc.font.width(text) / 2.0F, 0,
            0xFF000000 | (color & 0xFFFFFF), true, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH,
            0x40000000, 15728880);
        pose.popPose();
    }

    private static void addRibbonVertex(VertexConsumer consumer, PoseStack pose, Vec3 point, int color) {
        consumer.addVertex(pose.last().pose(), (float) point.x, (float) point.y, (float) point.z)
            .setColor(red(color), green(color), blue(color), 1.0F);
    }

    private static RenderType createTracerRibbon() {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setOutputState(RenderStateShard.MAIN_TARGET)
            .createCompositeState(false);
        return RenderType.create("orevision_tracer_ribbon",
            com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 256, false, false, state);
    }

    private static float red(int color) { return ((color >> 16) & 255) / 255.0F; }
    private static float green(int color) { return ((color >> 8) & 255) / 255.0F; }
    private static float blue(int color) { return (color & 255) / 255.0F; }

    private static void beginOreScan(Minecraft mc, int chunkX, int chunkZ) {
        scanCenterChunkX = chunkX;
        scanCenterChunkZ = chunkZ;
        scanRange = OreVisionConfig.oreRange;
        int centerX = chunkX * 16 + 8;
        int centerZ = chunkZ * 16 + 8;
        scanX = centerX - scanRange;
        scanZ = centerZ - scanRange;
        scanMinY = mc.level.getMinBuildHeight();
        scanMaxY = Math.min(mc.level.getMaxBuildHeight(), mc.player.blockPosition().getY() + 17);
        scanY = scanMinY;
        SCANNING_ORES = new ArrayList<>();
        scanInProgress = scanMinY < scanMaxY;
    }

    // Scan a small fixed number of block positions per rendered frame instead of
    // freezing the client while checking the entire volume in one pass.
    private static void advanceOreScan(Minecraft mc, int budget) {
        int processed = 0;
        int centerX = scanCenterChunkX * 16 + 8;
        int centerZ = scanCenterChunkZ * 16 + 8;
        int rangeSquared = scanRange * scanRange;
        int maxX = centerX + scanRange;
        int maxZ = centerZ + scanRange;
        while (scanInProgress && processed < budget) {
            if (scanX > maxX) {
                ORE_POSITIONS = SCANNING_ORES;
                SCANNING_ORES = new ArrayList<>();
                scanInProgress = false;
                lastCompletedScanTick = mc.level.getGameTime();
                break;
            }
            int dx = scanX - centerX;
            int dz = scanZ - centerZ;
            if (dx * dx + dz * dz <= rangeSquared) {
                SCAN_CURSOR.set(scanX, scanY, scanZ);
                if (mc.level.hasChunkAt(SCAN_CURSOR)) {
                    int ore = oreIndex(mc.level.getBlockState(SCAN_CURSOR).getBlock());
                    if (ore >= 0) SCANNING_ORES.add(new OreEntry(SCAN_CURSOR.immutable(), ore));
                }
            }
            processed++;
            scanY++;
            if (scanY >= scanMaxY) {
                scanY = scanMinY;
                scanZ++;
                if (scanZ > maxZ) {
                    scanZ = centerZ - scanRange;
                    scanX++;
                }
            }
        }
    }

    private static int oreIndex(Block block) {
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) return 0;
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return 1;
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) return 2;
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) return 3;
        if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) return 4;
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) return 5;
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) return 6;
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) return 7;
        if (block == Blocks.NETHER_QUARTZ_ORE) return 8;
        if (block == Blocks.ANCIENT_DEBRIS) return 9;
        return -1;
    }

    private static RenderType createThroughWallsLines(int width) {
        RenderType.CompositeState state = RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
            .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(width)))
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
            .setCullState(RenderStateShard.NO_CULL)
            .setWriteMaskState(RenderStateShard.COLOR_WRITE)
            .setOutputState(RenderStateShard.MAIN_TARGET)
            .createCompositeState(false);
        return RenderType.create("orevision_through_walls", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.LINES, 256, false, false, state);
    }
}
