package com.orevision;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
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
import java.util.OptionalDouble;

@EventBusSubscriber(modid = OreVision.MOD_ID, value = Dist.CLIENT)
public final class OreVisionRenderer {
    private static final List<BlockPos> ORE_POSITIONS = new ArrayList<>();
    private static long lastScanTick = -1;
    private OreVisionRenderer() {}

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || event.getPoseStack() == null) return;
        if (!OreVisionConfig.xrayEnabled && !OreVisionConfig.playersEnabled && !OreVisionConfig.mobsEnabled) return;

        long tick = mc.level.getGameTime();
        if (OreVisionConfig.xrayEnabled && tick != lastScanTick && tick % 10 == 0) {
            refreshOreCache(mc.player.blockPosition(), OreVisionConfig.oreRange);
            lastScanTick = tick;
        }

        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        RenderType type = createThroughWallsLines(OreVisionConfig.outlineWidth);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(type);

        if (OreVisionConfig.xrayEnabled) {
            for (BlockPos pos : ORE_POSITIONS) {
                int ore = oreIndex(mc.level.getBlockState(pos).getBlock());
                if (ore < 0 || !OreVisionConfig.oreEnabled[ore]) continue;
                int color = OreVisionConfig.oreColors[ore];
                float red = ((color >> 16) & 255) / 255.0F;
                float green = ((color >> 8) & 255) / 255.0F;
                float blue = (color & 255) / 255.0F;
                LevelRenderer.renderLineBox(pose, lines, new AABB(pos).inflate(0.002), red, green, blue, 1.0F);
            }
        }
        if (OreVisionConfig.playersEnabled) {
            for (Player target : mc.level.players()) {
                if (target == mc.player || !target.isAlive()) continue;
                LevelRenderer.renderLineBox(pose, lines, target.getBoundingBox().inflate(0.04), 1.0F, 0.25F, 0.25F, 1.0F);
            }
        }
        if (OreVisionConfig.mobsEnabled) {
            AABB searchArea = mc.player.getBoundingBox().inflate(48.0);
            for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class, searchArea,
                    entity -> entity.isAlive() && !(entity instanceof Player))) {
                LevelRenderer.renderLineBox(pose, lines, target.getBoundingBox().inflate(0.04), 0.75F, 0.25F, 1.0F, 1.0F);
            }
        }
        buffers.endBatch(type);
        pose.popPose();
    }

    private static void refreshOreCache(BlockPos center, int range) {
        ORE_POSITIONS.clear();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int rangeSquared = range * range;
        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    if (x*x + y*y + z*z > rangeSquared) continue;
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    if (oreIndex(Minecraft.getInstance().level.getBlockState(cursor).getBlock()) >= 0) {
                        ORE_POSITIONS.add(cursor.immutable());
                    }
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
        return RenderType.create("orevision_through_walls", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.LINES, 256, false, false, state);
    }
}