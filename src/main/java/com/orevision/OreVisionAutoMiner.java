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
import net.minecraft.tags.FluidTags;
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
    private static int scanRadius;
    private static int scanVertical;
    private static boolean scanningWide;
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
        // Keep navigation deterministic: mine corridor cells in route order.
        // A direct ray toward the ore used to interrupt movement every tick
        // and could pull the camera away from the active tunnel direction.

        int verticalDelta = bestOre.getY() - playerPos.getY();
        if (horizontalDistance > 1.25D) {
            digCorridor(mc, bestOre);
            return;
        }

        if (verticalDelta > 0) {
            // If the ore or a block directly between the player and the ore is
            // already within vanilla reach, mine it first. This is essential for
            // ores directly overhead: the staircase planner must not just jump
            // beneath a block it could already break.
            if (tryMineTargetLine(mc, bestOre)) return;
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
        BlockPos mined = pickupOrigin;
        pickupOrigin = null;
        pickupTicks = 0;
        pickupMissingTicks = 0;
        releaseMovement(mc);
        stopBreaking(mc);

        // Work the same vein before starting another wide-area search.
        BlockPos nearby = findNearbyOre(mc, mined, 6);
        if (nearby != null) {
            bestOre = nearby;
            bestDistance = mc.player.blockPosition().distToCenterSqr(
                nearby.getX(), nearby.getY(), nearby.getZ());
            scanning = false;
            routeTarget = null;
            routeDirection = null;
            scanCooldown = 0;
        } else {
            scanCooldown = 2;
        }
    }

    private static BlockPos findNearbyOre(Minecraft mc, BlockPos origin, int radius) {
        if (mc == null || mc.level == null || origin == null) return null;
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        int r2 = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > r2) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    if (!mc.level.hasChunkAt(pos)) continue;
                    if (!isEnabledOre(getBlockStateSafe(mc, pos).getBlock())) continue;
                    double distance = mc.player.blockPosition().distToCenterSqr(
                        pos.getX(), pos.getY(), pos.getZ());
                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        nearest = pos.immutable();
                    }
                }
            }
        }
        return nearest;
    }

    private static void beginScan(Minecraft mc) {
        scanOrigin = mc.player.blockPosition();
        // Search a compact area first so nearby veins always beat distant ores.
        // The local cube fits inside one scan budget; only if it is empty do we
        // expand to the configured radius and full vertical range.
        scanRadius = 8;
        scanVertical = 8;
        scanningWide = false;
        configureScanBounds(mc, scanRadius, scanVertical);
        bestOre = null;
        bestDistance = Double.MAX_VALUE;
        scanning = true;
    }

    private static void configureScanBounds(Minecraft mc, int radius, int vertical) {
        scanRadius = radius;
        scanVertical = vertical;
        scanX = scanOrigin.getX() - radius;
        scanZ = scanOrigin.getZ() - radius;
        scanY = Math.max(mc.level.getMinBuildHeight(), scanOrigin.getY() - vertical);
        scanMaxY = Math.min(mc.level.getMaxBuildHeight(), scanOrigin.getY() + vertical + 1);
        scanMaxX = scanOrigin.getX() + radius;
        scanMaxZ = scanOrigin.getZ() + radius;
    }

    private static void advanceScan(Minecraft mc) {
        if (mc == null || mc.level == null || scanOrigin == null) {
            scanning = false;
            bestOre = null;
            return;
        }
        int processed = 0;
        int rangeSquared = scanRadius * scanRadius;
        while (scanning && processed < SCAN_BUDGET) {
            if (scanX > scanMaxX) {
                if (!scanningWide && bestOre == null) {
                    int range = Math.max(8, Math.min(48, OreVisionConfig.autoMinerRange));
                    scanningWide = true;
                    configureScanBounds(mc, range, VERTICAL_SCAN);
                    rangeSquared = range * range;
                    continue;
                }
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
                        // Compare every candidate in the local search area; the
                        // first block in scan order is not necessarily nearby.
                        double distance = scanOrigin.distToCenterSqr(pos.getX(), pos.getY(), pos.getZ());
                        if (distance > 2.0 && distance < bestDistance) {
                            bestDistance = distance;
                            bestOre = pos.immutable();
                        }
                    }
                }
            }
            processed++;
            scanY++;
            if (scanY >= scanMaxY) {
                scanY = Math.max(mc.level.getMinBuildHeight(), scanOrigin.getY() - scanVertical);
                scanZ++;
                if (scanZ > scanMaxZ) {
                    scanZ = scanOrigin.getZ() - scanRadius;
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
        // Keep a cardinal route instead of walking diagonally between two
        // blocks. Finish the current axis before turning onto the next one.
        // Keep one route axis locked until it is reached. Switching to the
        // dominant axis every tick caused direction ping-pong near corners.
        // Do not strafe: turn to the next cardinal axis only after alignment,
        // then walk straight down that lane.
        if (Math.abs(dx) < 0.75D && Math.abs(dz) < 0.75D) {
            routeDirection = null;
            releaseMovement(mc);
            releaseStrafe(mc);
            stopBreaking(mc);
            return;
        }
        if (routeDirection == null) {
            routeDirection = Math.abs(dx) >= Math.abs(dz)
                ? (dx >= 0.0D ? Direction.EAST : Direction.WEST)
                : (dz >= 0.0D ? Direction.SOUTH : Direction.NORTH);
        } else {
            double activeError = routeDirection.getAxis() == Direction.Axis.X ? dx : dz;
            double otherError = routeDirection.getAxis() == Direction.Axis.X ? dz : dx;
            // Use a narrow alignment window for turns. The previous overlapping
            // thresholds let the route switch back immediately at corners,
            // causing left-right oscillation and repeated missed turns.
            if (Math.abs(activeError) <= 0.35D && Math.abs(otherError) > 0.85D) {
                routeDirection = routeDirection.getAxis() == Direction.Axis.X
                    ? (otherError >= 0.0D ? Direction.SOUTH : Direction.NORTH)
                    : (otherError >= 0.0D ? Direction.EAST : Direction.WEST);
            } else if ((routeDirection == Direction.EAST && activeError < -0.75D)
                    || (routeDirection == Direction.WEST && activeError > 0.75D)
                    || (routeDirection == Direction.SOUTH && activeError < -0.75D)
                    || (routeDirection == Direction.NORTH && activeError > 0.75D)) {
                // We passed the waypoint. Re-plan from the current position
                // instead of continuing to walk away from the target.
                routeDirection = Math.abs(dx) >= Math.abs(dz)
                    ? (dx >= 0.0D ? Direction.EAST : Direction.WEST)
                    : (dz >= 0.0D ? Direction.SOUTH : Direction.NORTH);
            }
        }
        Direction direction = routeDirection;
        if (direction == null) {
            releaseMovement(mc);
            stopBreaking(mc);
            return;
        }
        float tunnelYaw = direction.toYRot();
        mc.player.setYRot(tunnelYaw);
        mc.player.setYHeadRot(tunnelYaw);
        mc.player.setXRot(0.0F);
        releaseStrafe(mc);

        BlockPos feetBlock = mc.player.blockPosition().relative(direction);
        BlockPos headBlock = feetBlock.above();
        BlockState floorState = getBlockStateSafe(mc, feetBlock.below());
        // Lava is a hard navigation hazard: never walk into it or attempt to mine it.
        // If the current corridor axis is unsafe, take the remaining cardinal axis
        // first; the route planner will return to the target axis after alignment.
        boolean lavaAhead = isLava(getBlockStateSafe(mc, feetBlock))
            || isLava(getBlockStateSafe(mc, headBlock))
            || isLava(getBlockStateSafe(mc, headBlock.above()))
            || isLava(floorState);
        if (lavaAhead) {
            double remaining = direction.getAxis() == Direction.Axis.X ? dz : dx;
            if (Math.abs(remaining) > 0.75D) {
                routeDirection = direction.getAxis() == Direction.Axis.X
                    ? (remaining >= 0.0D ? Direction.SOUTH : Direction.NORTH)
                    : (remaining >= 0.0D ? Direction.EAST : Direction.WEST);
                stopBreaking(mc);
                releaseMovement(mc);
            } else {
                // No second target axis is available for a safe detour. Skip this
                // ore rather than risk walking into a lava pocket.
                abandonTarget(mc);
            }
            return;
        }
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
        BlockState feetAheadState = getBlockStateSafe(mc, feetBlock);
        BlockState headAheadState = getBlockStateSafe(mc, headBlock);
        BlockState upperAheadState = getBlockStateSafe(mc, headBlock.above());

        // A normal one-block obstacle is climbable in vanilla. Prefer jumping
        // onto it instead of mining it away, provided there is enough headroom
        // and a safe floor under the player's current position.
        if (!feetAheadState.isAir() && safeToStand(feetAheadState)
                && headAheadState.isAir() && upperAheadState.isAir()
                && safeToStand(floorState)) {
            stopBreaking(mc);
            holdForwardAndJump(mc, direction);
            return;
        }

        if (!feetAheadState.isAir()) obstruction = feetBlock;
        else if (!headAheadState.isAir()) obstruction = headBlock;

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

    /** Holds vanilla forward+jump inputs while facing a verified safe one-block step. */
    private static void holdForwardAndJump(Minecraft mc, Direction direction) {
        float yaw = direction.toYRot();
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.setXRot(0.0F);
        releaseStrafe(mc);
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
            // First clear the block directly above the player, then the ceiling.
            // Without this check the miner could keep jumping into its own roof
            // and never make progress toward an elevated ore.
            BlockPos currentHead = feet.above();
            BlockPos currentCeiling = feet.above(2);
            BlockState currentHeadState = getBlockStateSafe(mc, currentHead);
            BlockState currentCeilingState = getBlockStateSafe(mc, currentCeiling);
            BlockPos overheadObstruction = !currentHeadState.isAir() ? currentHead
                : (!currentCeilingState.isAir() ? currentCeiling : null);
            if (overheadObstruction != null) {
                BlockState overheadState = getBlockStateSafe(mc, overheadObstruction);
                if (!safeToMine(overheadState) || overheadState.getDestroySpeed(mc.level, overheadObstruction) < 0.0F
                        || overheadState.hasBlockEntity()) {
                    abandonTarget(mc);
                    return;
                }
                releaseMovement(mc);
                mineBlock(mc, overheadObstruction, Direction.DOWN);
                return;
            }

            BlockPos step = feet.relative(stairDirection);
            BlockPos clearance = step.above();
            BlockPos upperClearance = clearance.above();
            BlockState stepState = getBlockStateSafe(mc, step);
            BlockState clearanceState = getBlockStateSafe(mc, clearance);
            BlockState upperClearanceState = getBlockStateSafe(mc, upperClearance);

            if (!safeToStand(stepState) || isLava(clearanceState) || isLava(upperClearanceState)) {
                // No natural step in this direction. Search the other three
                // cardinal directions for a safe solid block to climb onto.
                Direction[] alternatives = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
                boolean found = false;
                for (Direction candidate : alternatives) {
                    if (candidate == stairDirection) continue;
                    BlockPos candidateStep = feet.relative(candidate);
                    BlockState candidateState = getBlockStateSafe(mc, candidateStep);
                    BlockPos candidateClearance = candidateStep.above();
                    BlockPos candidateUpperClearance = candidateClearance.above();
                    if (safeToStand(candidateState)
                            && !isLava(getBlockStateSafe(mc, candidateClearance))
                            && !isLava(getBlockStateSafe(mc, candidateUpperClearance))) {
                        stairDirection = candidate;
                        step = candidateStep;
                        clearance = step.above();
                        upperClearance = clearance.above();
                        clearanceState = getBlockStateSafe(mc, clearance);
                        upperClearanceState = getBlockStateSafe(mc, upperClearance);
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    // No natural step is available in the four adjacent cells.
                    // Do not spam jump in place: move toward the target-facing
                    // side only if its feet/head cells are clear, then retry the
                    // staircase search from the new block column.
                    BlockPos forwardCell = feet.relative(stairDirection);
                    BlockPos forwardHead = forwardCell.above();
                    if (getBlockStateSafe(mc, forwardCell).isAir()
                            && getBlockStateSafe(mc, forwardHead).isAir()
                            && !isLava(getBlockStateSafe(mc, forwardCell.below()))) {
                        stopBreaking(mc);
                        mc.player.setYRot(stairDirection.toYRot());
                        mc.player.setYHeadRot(stairDirection.toYRot());
                        mc.player.setXRot(0.0F);
                        if (!controlsForward) {
                            wasForwardDown = mc.options.keyUp.isDown();
                            controlsForward = true;
                        }
                        mc.options.keyUp.setDown(true);
                    } else {
                        releaseMovement(mc);
                        stopBreaking(mc);
                    }
                    return;
                }
            }

            BlockPos blockedHeadroom = !clearanceState.isAir() ? clearance
                : (!upperClearanceState.isAir() ? upperClearance : null);
            if (blockedHeadroom != null) {
                BlockState blockedState = getBlockStateSafe(mc, blockedHeadroom);
                if (!safeToMine(blockedState) || blockedState.getDestroySpeed(mc.level, blockedHeadroom) < 0.0F
                        || blockedState.hasBlockEntity()) {
                    abandonTarget(mc);
                    return;
                }
                releaseMovement(mc);
                mineBlock(mc, blockedHeadroom, Direction.DOWN);
                return;
            }

            stopBreaking(mc);
            mc.player.setYRot(stairDirection.toYRot());
            mc.player.setYHeadRot(stairDirection.toYRot());
            mc.player.setXRot(0.0F);
            holdForwardAndJump(mc, stairDirection);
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
        // First look for a previously cleared staircase step in the direction
        // of the lower ore. The destination is one block lower, with two clear
        // body blocks and a solid landing. Walk down it instead of treating the
        // missing floor as a dangerous hole.
        Direction stairDown = findSafeDownStep(mc, feet, target);
        if ( (stairDown != null) ) {
            stopBreaking(mc);
            mc.player.setYRot(stairDown.toYRot());
            mc.player.setYHeadRot(stairDown.toYRot());
            mc.player.setXRot(0.0F);
            if (!controlsForward) {
                wasForwardDown = mc.options.keyUp.isDown();
                controlsForward = true;
            }
            mc.options.keyUp.setDown(true);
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
            // The floor was already removed by this miner. The landing was
            // validated above, so release controls and let normal gravity carry
            // the player down one block; do not abandon the target.
            stopBreaking(mc);
            releaseMovement(mc);
        }
    }


    /** Finds an already dug one-block staircase step leading toward a lower target. */
    private static Direction findSafeDownStep(Minecraft mc, BlockPos feet, BlockPos target) {
        if (mc == null || mc.player == null || feet == null || target == null) return null;
        double dx = target.getX() + 0.5D - mc.player.getX();
        double dz = target.getZ() + 0.5D - mc.player.getZ();
        Direction preferred = null;
        if (Math.abs(dx) > Math.abs(dz) && Math.abs(dx) > 0.15D) {
            preferred = dx >= 0.0D ? Direction.EAST : Direction.WEST;
        } else if (Math.abs(dz) > 0.15D) {
            preferred = dz >= 0.0D ? Direction.SOUTH : Direction.NORTH;
        } else if (routeDirection != null && routeDirection.getAxis() != Direction.Axis.Y) {
            preferred = routeDirection;
        } else {
            Direction facing = Direction.fromYRot(mc.player.getYRot());
            if (facing.getAxis() != Direction.Axis.Y) preferred = facing;
        }

        Direction[] order = {preferred, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (int i = 0; i < order.length; i++) {
            Direction direction = order[i];
            if (direction == null) continue;
            boolean duplicate = false;
            for (int j = 0; j < i; j++) {
                if (order[j] == direction) { duplicate = true; break; }
            }
            if (duplicate) continue;

            BlockPos lowerFeet = feet.relative(direction).below();
            BlockPos lowerHead = lowerFeet.above();
            BlockPos lowerFloor = lowerFeet.below();
            if (getBlockStateSafe(mc, lowerFeet).isAir()
                    && getBlockStateSafe(mc, lowerHead).isAir()
                    && safeToStand(getBlockStateSafe(mc, lowerFloor))) {
                return direction;
            }
        }
        return null;
    }

    private static boolean isLava(BlockState state) {
        return state != null && state.getFluidState().is(FluidTags.LAVA);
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
