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
    private static final int RANGE = 16;
    private static final List<BlockPos> ORE_POSITIONS = new ArrayList<>();
    private static long lastScanTick = -1;

    private OreVisionRenderer() {}

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || event.getPoseStack() == null) return;
        if (!OreVisionConfig.xrayEnabled && !OreVisionConfig.playersEnabled && !OreVisionConfig.mobsEnabled) return;

        long tick = mc.level.getGameTime();
        if (OreVisionConfig.xrayEnabled && tick != lastScanTick && tick % 5 == 0) {
            refreshOreCache(mc.player.blockPosition());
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
                Block block = mc.level.getBlockState(pos).getBlock();
                float[] color = oreColor(block);
                if (color == null) continue;
                AABB box = new AABB(pos).inflate(0.002);
                LevelRenderer.renderLineBox(pose, lines, box, color[0], color[1], color[2], 1.0F);
            }
        }

        if (OreVisionConfig.playersEnabled) {
            for (Player target : mc.level.players()) {
                if (target == mc.player || !target.isAlive()) continue;
                AABB box = target.getBoundingBox().inflate(0.04);
                LevelRenderer.renderLineBox(pose, lines, box, 1.0F, 0.25F, 0.25F, 1.0F);
            }
        }

        if (OreVisionConfig.mobsEnabled) {
            AABB searchArea = mc.player.getBoundingBox().inflate(48.0);
            for (LivingEntity target : mc.level.getEntitiesOfClass(LivingEntity.class, searchArea,
                    entity -> entity.isAlive() && !(entity instanceof Player))) {
                AABB box = target.getBoundingBox().inflate(0.04);
                LevelRenderer.renderLineBox(pose, lines, box, 0.75F, 0.25F, 1.0F, 1.0F);
            }
        }

        buffers.endBatch(type);
        pose.popPose();
    }

    private static void refreshOreCache(BlockPos center) {
        ORE_POSITIONS.clear();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -RANGE; x <= RANGE; x++) {
            for (int y = -RANGE; y <= RANGE; y++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    if (isOreBlock(Minecraft.getInstance().level.getBlockState(cursor).getBlock())) {
                        ORE_POSITIONS.add(cursor.immutable());
                    }
                }
            }
        }
    }

    private static boolean isOreBlock(Block block) { return oreColor(block) != null; }

    private static float[] oreColor(Block block) {
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) return new float[]{0.15F, 0.95F, 1.0F};
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return new float[]{0.2F, 1.0F, 0.25F};
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) return new float[]{1.0F, 0.8F, 0.1F};
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) return new float[]{0.85F, 0.85F, 0.85F};
        if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) return new float[]{1.0F, 0.45F, 0.15F};
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) return new float[]{1.0F, 0.1F, 0.1F};
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) return new float[]{0.2F, 0.35F, 1.0F};
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) return new float[]{0.25F, 0.25F, 0.25F};
        if (block == Blocks.NETHER_QUARTZ_ORE) return new float[]{1.0F, 1.0F, 1.0F};
        if (block == Blocks.ANCIENT_DEBRIS) return new float[]{0.65F, 0.25F, 0.15F};
        return null;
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