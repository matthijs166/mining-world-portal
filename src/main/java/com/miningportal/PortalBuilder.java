package com.miningportal;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Places portal blocks and builds new dirt portals. */
public final class PortalBuilder {
    public static final int WIDTH = 2;
    public static final int HEIGHT = 3;

    private PortalBuilder() {}

    /** Fills the interior of a detected frame with portal blocks. */
    public static void fill(Level level, PortalShape shape) {
        BlockState portal = MiningPortalMod.MINING_PORTAL.get().defaultBlockState()
                .setValue(MiningPortalBlock.AXIS, shape.axis());
        for (BlockPos pos : shape.interior()) {
            level.setBlock(pos, portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public static Optional<BlockPos> build(ServerLevel level, BlockPos near) {
        for (int radius = 0; radius <= PortalTeleporter.SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    int x = near.getX() + dx;
                    int z = near.getZ() + dz;
                    if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, level.getMinBuildHeight(), z))) {
                        continue;
                    }
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    BlockPos origin = new BlockPos(x, y, z);
                    if (canBuild(level, origin)) {
                        place(level, origin);
                        return Optional.of(origin);
                    }
                }
            }
        }
        return Optional.empty();
    }

    static boolean canBuild(ServerLevel level, BlockPos origin) {
        if (origin.getY() <= level.getMinBuildHeight()
                || origin.getY() + HEIGHT >= level.getMaxBuildHeight()) {
            return false;
        }
        for (int x = -1; x <= WIDTH; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos floor = origin.offset(x, -1, z);
                if (!level.getWorldBorder().isWithinBounds(floor)) {
                    return false;
                }
                BlockState floorState = level.getBlockState(floor);
                boolean frameFloor = z == 0 && x >= 0 && x < WIDTH;
                if (frameFloor && !floorState.isAir() && !floorState.is(Blocks.DIRT)
                        && !floorState.is(Blocks.GRASS_BLOCK)) {
                    return false;
                }
                if (!frameFloor && !floorState.isAir() && !floorState.isSolid()) {
                    return false;
                }
                for (int y = 0; y <= HEIGHT; y++) {
                    if (!level.getBlockState(origin.offset(x, y, z)).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static void place(ServerLevel level, BlockPos origin) {
        BlockState dirt = MiningPortalMod.FRAME_BLOCK.defaultBlockState();

        // Fill air below the footprint without removing existing blocks.
        for (int x = -1; x <= WIDTH; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos floor = origin.offset(x, -1, z);
                if (level.getBlockState(floor).isAir()) {
                    level.setBlock(floor, dirt, Block.UPDATE_CLIENTS);
                }
            }
        }

        // frame (corners are not needed)
        for (int x = 0; x < WIDTH; x++) {
            level.setBlock(origin.offset(x, -1, 0), dirt, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(x, HEIGHT, 0), dirt, Block.UPDATE_CLIENTS);
        }
        for (int y = 0; y < HEIGHT; y++) {
            level.setBlock(origin.offset(-1, y, 0), dirt, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(WIDTH, y, 0), dirt, Block.UPDATE_CLIENTS);
        }

        PortalShape shape = PortalShape.find(origin, Direction.Axis.X,
                p -> level.getBlockState(p).is(MiningPortalMod.FRAME_BLOCK),
                p -> PortalIgnition.isEmpty(level.getBlockState(p))).orElseThrow();
        fill(level, shape);
    }
}
