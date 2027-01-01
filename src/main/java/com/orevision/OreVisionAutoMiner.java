package com.orevision;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Conservative client-side tunnelling miner.
 * It searches loaded blocks for enabled X-Ray ores, clears a two-block-high
 * straight corridor with normal block-breaking calls, then mines the ore.
 */
public final class OreVisionAutoMiner {
    private static final int SCAN_BUDGET = 8192;
    private static final int VERTICAL_SCAN = 128;
    private static int scanX, scanY, scanZ, scanMaxX, scanMaxY, scanMaxZ;
    private static BlockPos scanOrigin;
    private static BlockPos bestOre;
    private static double bestDistance = Double.MAX_VALUE;
    private static boolean scanning;
    private static int scanCooldown;
    private static BlockPos breakingPos;
    private static int breakingTicks;
    private static boolean wasForwardDown;
    private static boolean controlsForward;
    private static boolean wasJumpDown;
    private static boolean controlsJump;
    private static boolean controlsStrafe;
    private static boolean wasLeftDown;
    private static boolean wasRightDown;
    private static BlockPos routeTarget;
    private static Direction routeDirection;
    private static BlockPos pickupOrigin;
    private static int pickupTicks;
    private static int pickupMissingTicks;

    private OreVisionAutoMiner() {}

    public static void tick(Minecraft mc) {
        if (!OreVisionConfig.autoMinerEnabled || mc.player == null || mc.level == null
                || mc.gameMode == null || mc.screen != null || mc.player.isSpectator()) {
            stop(mc);
            return;
        }
        if (mc.gameMode.getPlayerMode() == GameType.CREATIVE) {
            stop(mc);
            return;
        }
        if (OreVisionConfig.freecamEnabled || OreVisionConfig.flyHackEnabled) {
            stop(mc);
            return;
        }

        if (scanCooldown > 0) scanCooldown--;
        // Keep the selected position in a local snapshot and validate it before
        // any world lookup. A stale/null target must never reach Level#getBlockState.
        BlockPos currentTarget = bestOre;
        if (currentTarget == null) {
            routeTarget = null;
            routeDirection = null;
        } else if (!currentTarget.equals(routeTarget)) {
            routeTarget = currentTarget.immutable();
            routeDirection = null;
        }
        if (currentTarget != null) {
            // Keep the lock if the target chunk is temporarily unavailable.
            // Do not replace a valid target with a new scan while it is out of view.
            if (!mc.level.hasChunkAt(currentTarget)) {
                stopBreaking(mc);
                releaseMovement(mc);
                return;
            }
            BlockState targetState = getBlockStateSafe(mc, currentTarget);
            if (targetState.isAir()) {
                beginPickup(currentTarget);
                bestOre = null;
                stopBreaking(mc);
            } else if (!isEnabledOre(targetState.getBlock())) {
                bestOre = null;
                stopBreaking(mc);
            }
        }
        if (pickupOrigin != null) {
            tickPickup(mc);
            return;
        }
        if (bestOre == null && !scanning && scanCooldown == 0) beginScan(mc);

        if (scanning) {
            advanceScan(mc);
            // Start moving as soon as the first eligible ore is found. Keep
            // scanning in the background and let a closer candidate replace
            // the provisional target; routeTarget is reset when that happens.
            if (bestOre == null) {
                releaseMovement(mc);
                return;
            }
        }
        if (bestOre == null) {
            releaseMovement(mc);
            return;
        }

        BlockPos playerPos = mc.player.blockPosition();
        double horizontalDistance = Math.sqrt(
            Math.pow(bestOre.getX() + 0.5 - mc.player.getX(), 2)
            + Math.pow(bestOre.getZ() + 0.5 - mc.player.getZ(), 2));
        aimAt(mc, bestOre.getX() + 0.5, bestOre.getY() + 0.5, bestOre.getZ() + 0.5);

        // Reach the target's horizontal column before attempting a vertical
        // transition. Digging upward from far away only clears the ceiling and
        // makes the player jump in place without getting closer to the ore.
        // Try the real crosshair line before corridor routing, so a reachable
        // ore or safe obstruction is mined instead of being walked past.
        if (tryMineTargetLine(mc, bestOre)) return;

        int verticalDelta = bestOre.getY() - playerPos.getY();
        if (horizontalDistance > 1.25D) {
            digCorridor(mc, bestOre);
            return;
        }

        if (verticalDelta > 0) {
            // We have reached the ore's horizontal column. Drop the old
            // corridor heading before starting a vertical staircase so a
            // chosen stair direction cannot poison the next horizontal route.
            routeDirection = null;
            digVerticalStep(mc, true, bestOre);
            return;
        }
        if (verticalDelta < 0) {
            digVerticalStep(mc, false, bestOre);
            return;
        }

        if (horizontalDistance <= 4.5) {
            releaseMovement(mc);
            var hit = mc.player.pick(5.0D, 1.0F, false);
            if (hit instanceof net.minecraft.world.phys.BlockHitResult blockHit
                    && blockHit.getBlockPos().equals(bestOre)) {
                mineBlock(mc, bestOre, blockHit.getDirection());
            } else {
                digCorridor(mc, bestOre);
            }
            if (bestOre != null && getBlockStateSafe(mc, bestOre).isAir()) {
                beginPickup(bestOre);
                bestOre = null;
                stopBreaking(mc);
            }
            return;
        }
        digCorridor(mc, bestOre);
    }


    private static void beginPickup(BlockPos minedOre) {
        if (minedOre == null) return;
        pickupOrigin = minedOre.immutable();
        pickupTicks = 0;
        pickupMissingTicks = 0;
        scanning = false;
        routeTarget = null;
        routeDirection = null;
    }

    /** Walks into the freshly mined block to collect its drops normally. */
    private static void tickPickup(Minecraft mc) {
        if (pickupOrigin == null || mc.player == null || mc.level == null) return;
        pickupTicks++;
        if (pickupTicks > 100) {
            finishPickup(mc);
            return;
        }

        AABB searchBox = new AABB(pickupOrigin).inflate(4.0D, 3.0D, 4.0D);
        ItemEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, searchBox)) {
            if (item.isRemoved() || !item.isAlive()) continue;
            double fromOre = item.distanceToSqr(
                pickupOrigin.getX() + 0.5D, pickupOrigin.getY() + 0.5D, pickupOrigin.getZ() + 0.5D);
            if (fromOre > 16.0D) continue;
            double distance = mc.player.distanceToSqr(item);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = item;
            }
        }

        if (nearest == null) {
            pickupMissingTicks++;
            releaseMovement(mc);
            stopBreaking(mc);
            if (pickupMissingTicks >= 8) finishPickup(mc);
            return;
        }

        pickupMissingTicks = 0;
        if (Math.sqrt(nearestDistance) <= 1.15D) {
            releaseMovement(mc);
            stopBreaking(mc);
            if (pickupTicks >= 12) finishPickup(mc);
            return;
        }

        aimAt(mc, nearest.getX(), nearest.getY() + 0.15D, nearest.getZ());
        stopBreaking(mc);
        if (nearest.getY() > mc.player.getY() + 0.8D) {
            if (!controlsJump) {
                wasJumpDown = mc.options.keyJump.isDown();
                controlsJump = true;
            }
            mc.options.keyJump.setDown(true);
        } else if (controlsJump) {
            mc.options.keyJump.setDown(wasJumpDown);
            controlsJump = false;
        }
        if (!controlsForward) {
            wasForwardDown = mc.options.keyUp.isDown();
            controlsForward = true;
        }
        mc.options.keyUp.setDown(true);
    }

    private static void finishPickup(Minecraft mc) {
        pickupOrigin = null;
        pickupTicks = 0;
        pickupMissingTicks = 0;
        releaseMovement(mc);
        stopBreaking(mc);
        scanCooldown = 2;
    }

    private static void beginScan(Minecraft mc) {
        scanOrigin = mc.player.blockPosition();
        int range = Math.max(8, Math.min(48, OreVisionConfig.autoMinerRange));
        scanX = scanOrigin.getX() - range;
        scanZ = scanOrigin.getZ() - range;
        scanY = Math.max(mc.level.getMinBuildHeight(), scanOrigin.getY() - VERTICAL_SCAN);
        scanMaxY = Math.min(mc.level.getMaxBuildHeight(), scanOrigin.getY() + VERTICAL_SCAN + 1);
        scanMaxX = scanOrigin.getX() + range;
        scanMaxZ = scanOrigin.getZ() + range;
        bestOre = null;
        bestDistance = Double.MAX_VALUE;
        scanning = true;
    }

    private static void advanceScan(Minecraft mc) {
        if (mc == null || mc.level == null || scanOrigin == null) {
            scanning = false;
            bestOre = null;
            return;
        }
        int processed = 0;
        int range = Math.max(8, Math.min(48, OreVisionConfig.autoMinerRange));
        int rangeSquared = range * range;
        while (scanning && processed < SCAN_BUDGET) {
            if (scanX > scanMaxX) {
                scanning = false;
                scanCooldown = 30;
                break;
            }
            int dx = scanX - scanOrigin.getX();
            int dz = scanZ - scanOrigin.getZ();
            if (dx * dx + dz * dz <= rangeSquared) {
                BlockPos pos = new BlockPos(scanX, scanY, scanZ);
                if (pos != null && mc.level.hasChunkAt(pos)) {
                    Block block = getBlockStateSafe(mc, pos).getBlock();
                    if (isEnabledOre(block)) {
                        // Rank every candidate against the fixed scan origin. The player
                        // must not change the ranking while the scan is in progress.
                        double distance = scanOrigin.distToCenterSqr(pos.getX(), pos.getY(), pos.getZ());
                        if (distance < bestDistance && distance > 2.0) {
                            bestDistance = distance;
                            bestOre = pos.immutable();
                        }
                    }
                }
            }
            processed++;
            scanY++;
            if (scanY >= scanMaxY) {
                scanY = Math.max(mc.level.getMinBuildHeight(), scanOrigin.getY() - VERTICAL_SCAN);
                scanZ++;
                if (scanZ > scanMaxZ) {
                    scanZ = scanOrigin.getZ() - range;
                    scanX++;
                }
            }
        }
    }

    private static BlockState getBlockStateSafe(Minecraft mc, BlockPos pos) {
        if (mc == null || mc.level == null || pos == null
                || mc.level.isOutsideBuildHeight(pos) || !mc.level.hasChunkAt(pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return mc.level.getBlockState(pos);
    }

    private static boolean isEnabledOre(Block block) {
        int index = -1;
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) index = 0;
        else if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) index = 1;
        else if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) index = 2;
        else if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) index = 3;
        else if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) index = 4;
        else if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) index = 5;
        else if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) index = 6;
        else if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) index = 7;
        else if (block == Blocks.NETHER_QUARTZ_ORE) index = 8;
        else if (block == Blocks.ANCIENT_DEBRIS) index = 9;
        return index >= 0 && OreVisionConfig.oreEnabled[index];
    }

    private static void digCorridor(Minecraft mc, BlockPos target) {
        double dx = target.getX() + 0.5 - mc.player.getX();
        double dz = target.getZ() + 0.5 - mc.player.getZ();
        if (Math.abs(dx) < 0.75 && Math.abs(dz) < 0.75) {
            releaseMovement(mc);
            mineBlock(mc, target, Direction.UP);
            return;
        }

        // Keep a cardinal route instead of walking diagonally between two
        // blocks. Finish the current axis before turning onto the next one.
        if (routeDirection == null) {
            routeDirection = Math.abs(dx) >= Math.abs(dz)
                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        } else if ((routeDirection.getAxis() == Direction.Axis.X && Math.abs(dx) < 0.75)
                || (routeDirection.getAxis() == Direction.Axis.Z && Math.abs(dz) < 0.75)) {
            // The first axis is reached; turn only after the player is aligned
            // with the target coordinate on that axis.
            routeDirection = routeDirection.getAxis() == Direction.Axis.X
                ? (dz >= 0 ? Direction.SOUTH : Direction.NORTH)
                : (dx >= 0 ? Direction.EAST : Direction.WEST);
        } else if ((routeDirection == Direction.EAST && dx < -0.75)
                || (routeDirection == Direction.WEST && dx > 0.75)
                || (routeDirection == Direction.SOUTH && dz < -0.75)
                || (routeDirection == Direction.NORTH && dz > 0.75)) {
            // If momentum/collision carries the player past the target, never
            // keep walking away forever: reselect the closest remaining axis.
            routeDirection = Math.abs(dx) >= Math.abs(dz)
                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        }
        Direction direction = routeDirection;
        float tunnelYaw = direction.toYRot();
        mc.player.setYRot(tunnelYaw);
        mc.player.setYHeadRot(tunnelYaw);
        mc.player.setXRot(0.0F);

        // A player hitbox is narrower than one block, but it must stay on the
        // centerline. Strafe into the center of the current block lane first;
        // only then advance, preventing diagonal clipping between two blocks.
        // Lock the lane to the target block, not the player's current block.
        // Using floor(player position) makes the desired center jump by a full
        // block whenever the player crosses a block boundary, causing oscillation.
        double desiredX = direction.getAxis() == Direction.Axis.Z
            ? target.getX() + 0.5 - mc.player.getX() : 0.0;
        double desiredZ = direction.getAxis() == Direction.Axis.X
            ? target.getZ() + 0.5 - mc.player.getZ() : 0.0;
        double yawRadians = Math.toRadians(tunnelYaw);
        double leftX = Math.cos(yawRadians);
        double leftZ = Math.sin(yawRadians);
        double lateralError = desiredX * leftX + desiredZ * leftZ;
        Vec3 velocity = mc.player.getDeltaMovement();
        double lateralVelocity = velocity.x * leftX + velocity.z * leftZ;
        // Predict where momentum will carry the player over the next few ticks.
        // Steering against this predicted error brakes before crossing the lane.
        double predictedLateralError = lateralError - lateralVelocity * 3.5D;
        if (Math.abs(predictedLateralError) > 0.10D) {
            stopBreaking(mc);
            if (!controlsForward) {
                wasForwardDown = mc.options.keyUp.isDown();
                controlsForward = true;
            }
            mc.options.keyUp.setDown(false);
            if (!controlsStrafe) {
                wasLeftDown = mc.options.keyLeft.isDown();
                wasRightDown = mc.options.keyRight.isDown();
                controlsStrafe = true;
            }
            mc.options.keyLeft.setDown(predictedLateralError > 0.0);
            mc.options.keyRight.setDown(predictedLateralError < 0.0);
            return;
        }
        releaseStrafe(mc);

        BlockPos feetBlock = mc.player.blockPosition().relative(direction);
        BlockPos headBlock = feetBlock.above();
        BlockState floorState = getBlockStateSafe(mc, feetBlock.below());
        if (!safeToStand(floorState)) {
            // Permit a controlled one-block descent when the next cell has no
            // floor at the current level but has a safe landing one block down.
            // Previously this condition discarded the ore target immediately,
            // so the miner could never follow a tunnel down a natural slope.
            BlockState lowerLanding = getBlockStateSafe(mc, feetBlock.below(2));
            boolean clearDrop = getBlockStateSafe(mc, feetBlock).isAir()
                && getBlockStateSafe(mc, headBlock).isAir()
                && safeToStand(lowerLanding);
            if (!clearDrop) {
                // If the preferred axis is blocked by a missing/unsafe floor,
                // try the remaining target axis before abandoning the target.
                double remaining = direction.getAxis() == Direction.Axis.X ? dz : dx;
                if (Math.abs(remaining) > 0.75D) {
                    routeDirection = direction.getAxis() == Direction.Axis.X
                        ? (remaining >= 0.0D ? Direction.SOUTH : Direction.NORTH)
                        : (remaining >= 0.0D ? Direction.EAST : Direction.WEST);
                    stopBreaking(mc);
                    releaseMovement(mc);
                    return;
                }
                abandonTarget(mc);
                return;
            }
        }

        BlockPos obstruction = null;
        if (!getBlockStateSafe(mc, feetBlock).isAir()) obstruction = feetBlock;
        else if (!getBlockStateSafe(mc, headBlock).isAir()) obstruction = headBlock;

        if (obstruction != null) {
            BlockState state = getBlockStateSafe(mc, obstruction);
            if (!safeToMine(state) || state.getDestroySpeed(mc.level, obstruction) < 0.0F
                    || state.hasBlockEntity()) {
                abandonTarget(mc);
                return;
            }
            releaseMovement(mc);
            Direction face = direction.getOpposite();
            // Aim at the actual obstruction before starting the normal mining
            // action. The corridor heading is restored on the next movement tick.
            aimAt(mc, obstruction.getX() + 0.5, obstruction.getY() + 0.5,
                obstruction.getZ() + 0.5);
            mineBlock(mc, obstruction, face);
            return;
        }

        stopBreaking(mc);
        if (!controlsForward) {
            wasForwardDown = mc.options.keyUp.isDown();
            controlsForward = true;
        }
        mc.options.keyUp.setDown(true);
    }

    private static void releaseStrafe(Minecraft mc) {
        if (controlsStrafe) {
            mc.options.keyLeft.setDown(wasLeftDown);
            mc.options.keyRight.setDown(wasRightDown);
            controlsStrafe = false;
        }
    }


    /**
     * Tries to mine the selected ore, or the safe block directly obstructing
     * the sight line to it, whenever that block is within normal reach.
     */
    private static boolean tryMineTargetLine(Minecraft mc, BlockPos target) {
        if (target == null) return false;
        double distanceSqr = mc.player.distanceToSqr(
            target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        if (distanceSqr > 25.0D) return false;

        releaseMovement(mc);
        aimAt(mc, target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        var hit = mc.player.pick(5.0D, 0.0F, false);
        if (hit instanceof net.minecraft.world.phys.BlockHitResult blockHit) {
            BlockPos hitPos = blockHit.getBlockPos();
            BlockState hitState = getBlockStateSafe(mc, hitPos);
            if (!hitState.isAir() && safeToMine(hitState)
                    && hitState.getDestroySpeed(mc.level, hitPos) >= 0.0F
                    && !hitState.hasBlockEntity()) {
                mineBlock(mc, hitPos, blockHit.getDirection());
                return true;
            }
        }
        return false;
    }

    private static void digVerticalStep(Minecraft mc, boolean upward, BlockPos target) {
        BlockPos feet = mc.player.blockPosition();
        BlockPos obstruction;
        if (upward) {
            // Build a one-block staircase into solid terrain. Keep the block
            // at foot level as the step, clear the block above it, then walk
            // and jump onto that step. This avoids repeatedly jumping in place.
            // Pick the staircase direction from the ore's horizontal offset.
            // Never write this into routeDirection: that state belongs to the
            // horizontal tunnel planner and must not be changed by a vertical step.
            double targetDx = target == null ? 0.0D : target.getX() + 0.5D - mc.player.getX();
            double targetDz = target == null ? 0.0D : target.getZ() + 0.5D - mc.player.getZ();
            Direction stairDirection;
            if (Math.abs(targetDx) > Math.abs(targetDz) && Math.abs(targetDx) > 0.15D) {
                stairDirection = targetDx >= 0.0D ? Direction.EAST : Direction.WEST;
            } else if (Math.abs(targetDz) > 0.15D) {
                stairDirection = targetDz >= 0.0D ? Direction.SOUTH : Direction.NORTH;
            } else {
                stairDirection = Direction.fromYRot(mc.player.getYRot());
                if (stairDirection.getAxis() == Direction.Axis.Y) stairDirection = Direction.SOUTH;
            }
            BlockPos step = feet.relative(stairDirection);
            BlockPos clearance = step.above();
            BlockState stepState = getBlockStateSafe(mc, step);
            BlockState clearanceState = getBlockStateSafe(mc, clearance);

            if (!safeToStand(stepState)) {
                // No natural step in this direction. Search the other three
                // cardinal directions for a safe solid block to climb onto.
                Direction[] alternatives = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
                boolean found = false;
                for (Direction candidate : alternatives) {
                    if (candidate == stairDirection) continue;
                    BlockPos candidateStep = feet.relative(candidate);
                    BlockState candidateState = getBlockStateSafe(mc, candidateStep);
                    if (safeToStand(candidateState)) {
                        stairDirection = candidate;
                        step = candidateStep;
                        clearance = step.above();
                        clearanceState = getBlockStateSafe(mc, clearance);
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    // If the ore is already reachable, the below-target raycast
                    // above will mine it; otherwise do not jump blindly upward.
                    releaseMovement(mc);
                    stopBreaking(mc);
                    return;
                }
            }

            if (!clearanceState.isAir()) {
                if (!safeToMine(clearanceState) || clearanceState.getDestroySpeed(mc.level, clearance) < 0.0F
                        || clearanceState.hasBlockEntity()) {
                    abandonTarget(mc);
                    return;
                }
                releaseMovement(mc);
                mineBlock(mc, clearance, Direction.DOWN);
                return;
            }

            stopBreaking(mc);
            mc.player.setYRot(stairDirection.toYRot());
            mc.player.setYHeadRot(stairDirection.toYRot());
            mc.player.setXRot(0.0F);
            if (!controlsForward) {
                wasForwardDown = mc.options.keyUp.isDown();
                controlsForward = true;
            }
            mc.options.keyUp.setDown(true);
            if (!controlsJump) {
                wasJumpDown = mc.options.keyJump.isDown();
                controlsJump = true;
            }
            mc.options.keyJump.setDown(true);
            return;
        }

        // Only descend into a one-block-deep opening with a solid, safe landing
        // beneath it. This avoids deliberately digging a deep vertical drop.
        obstruction = feet.below();
        BlockPos landing = feet.below(2);
        BlockState landingState = getBlockStateSafe(mc, landing);
        if (!safeToStand(landingState)) {
            abandonTarget(mc);
            return;
        }
        BlockState floorState = getBlockStateSafe(mc, obstruction);
        if (!floorState.isAir()) {
            if (!safeToMine(floorState) || floorState.getDestroySpeed(mc.level, obstruction) < 0.0F
                    || floorState.hasBlockEntity()) {
                abandonTarget(mc);
                return;
            }
            releaseMovement(mc);
            mineBlock(mc, obstruction, Direction.UP);
        } else {
            stopBreaking(mc);
            releaseMovement(mc);
        }
    }

    private static boolean safeToStand(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        Block block = state.getBlock();
        return block != Blocks.MAGMA_BLOCK && block != Blocks.CAMPFIRE
            && block != Blocks.SOUL_CAMPFIRE && block != Blocks.FIRE
            && block != Blocks.SOUL_FIRE && block != Blocks.CACTUS
            && block != Blocks.POWDER_SNOW;
    }

    private static boolean safeToMine(BlockState state) {
        if (!state.getFluidState().isEmpty()) return false;
        Block block = state.getBlock();
        return block != Blocks.BEDROCK && block != Blocks.BARRIER
            && block != Blocks.OBSIDIAN && block != Blocks.CRYING_OBSIDIAN
            && block != Blocks.RESPAWN_ANCHOR && block != Blocks.END_PORTAL_FRAME
            && block != Blocks.END_PORTAL && block != Blocks.NETHER_PORTAL
            && block != Blocks.MAGMA_BLOCK && block != Blocks.CAMPFIRE
            && block != Blocks.SOUL_CAMPFIRE && block != Blocks.FIRE
            && block != Blocks.SOUL_FIRE && block != Blocks.CACTUS
            && block != Blocks.POWDER_SNOW;
    }

    private static void mineBlock(Minecraft mc, BlockPos pos, Direction face) {
        if (pos == null || !mc.level.hasChunkAt(pos)) {
            stopBreaking(mc);
            return;
        }
        BlockState state = getBlockStateSafe(mc, pos);
        if (state.isAir() || !safeToMine(state)
                || state.getDestroySpeed(mc.level, pos) < 0.0F || state.hasBlockEntity()) {
            stopBreaking(mc);
            return;
        }
        if (breakingPos == null || !breakingPos.equals(pos)) {
            stopBreaking(mc);
            breakingPos = pos.immutable();
            breakingTicks = 0;
        } else {
            breakingTicks++;
            if (breakingTicks > 240) {
                abandonTarget(mc);
                return;
            }
        }
        // Drive the normal client game-mode destroy sequence directly. This
        // is ticked once per client tick, so progress is advanced even when the
        // crosshair result has not yet been refreshed by the render loop.
        aimAt(mc, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (breakingTicks == 0) {
            mc.gameMode.startDestroyBlock(pos, face);
        } else {
            mc.gameMode.continueDestroyBlock(pos, face);
        }
    }

    private static void aimAt(Minecraft mc, double x, double y, double z) {
        double dx = x - mc.player.getX();
        double dy = y - (mc.player.getY() + mc.player.getEyeHeight());
        double dz = z - mc.player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float)-Math.toDegrees(Math.atan2(dy, horizontal));
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.setYHeadRot(yaw);
    }

    private static void abandonTarget(Minecraft mc) {
        bestOre = null;
        scanning = false;
        scanCooldown = 40;
        stopBreaking(mc);
        releaseMovement(mc);
    }

    private static void stopBreaking(Minecraft mc) {
        if (mc.gameMode != null && breakingPos != null) mc.gameMode.stopDestroyBlock();
        breakingPos = null;
        breakingTicks = 0;
    }

    private static void releaseMovement(Minecraft mc) {
        releaseStrafe(mc);
        if (controlsForward) {
            mc.options.keyUp.setDown(wasForwardDown);
            controlsForward = false;
        }
        if (controlsJump) {
            mc.options.keyJump.setDown(wasJumpDown);
            controlsJump = false;
        }
    }

    private static void stop(Minecraft mc) {
        stopBreaking(mc);
        releaseMovement(mc);
        scanning = false;
        bestOre = null;
        pickupOrigin = null;
        pickupTicks = 0;
        pickupMissingTicks = 0;
        scanCooldown = 0;
    }
}
