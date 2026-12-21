package com.miningportal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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

    /**
     * Builds a standard 4x5 dirt frame (2x3 interior) whose lowest interior block is at {@code base}
     * and lights it. The portal runs along the X axis. Returns the bottom interior position.
     */
    public static BlockPos build(Level level, BlockPos base) {
        int minY = level.getMinBuildHeight() + 1;
        int maxY = level.getMaxBuildHeight() - HEIGHT - 2;
        BlockPos origin = new BlockPos(base.getX(), Math.max(minY, Math.min(maxY, base.getY())), base.getZ());
        BlockState dirt = MiningPortalMod.FRAME_BLOCK.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // walkable platform and free space around the portal
        for (int x = -1; x <= WIDTH; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos floor = origin.offset(x, -1, z);
                if (!level.getBlockState(floor).isSolid()) {
                    level.setBlock(floor, dirt, Block.UPDATE_CLIENTS);
                }
                for (int y = 0; y < HEIGHT; y++) {
                    BlockPos p = origin.offset(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, air, Block.UPDATE_CLIENTS);
                    }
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
        return origin;
    }
}
