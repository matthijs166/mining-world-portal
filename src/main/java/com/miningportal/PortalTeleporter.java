package com.miningportal;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Finds or creates the matching portal in the destination dimension. */
public final class PortalTeleporter {
    public static final int SEARCH_RADIUS = 16;
    private static final int SEARCH_HEIGHT = 32;

    private PortalTeleporter() {}

    public static ResourceKey<Level> destinationOf(ResourceKey<Level> current) {
        return current.equals(MiningPortalMod.MINING_DIMENSION) ? Level.OVERWORLD : MiningPortalMod.MINING_DIMENSION;
    }

    public static DimensionTransition getTransition(ServerLevel from, Entity entity, BlockPos portalPos) {
        ServerLevel to = from.getServer().getLevel(destinationOf(from.dimension()));
        if (to == null) {
            return null;
        }
        BlockPos target = to.getWorldBorder().clampToBounds(portalPos.getX(), portalPos.getY(), portalPos.getZ());
        int surface = to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ());
        BlockPos wanted = new BlockPos(target.getX(), surface, target.getZ());

        BlockPos bottom = findExisting(to, wanted).orElseGet(() -> PortalBuilder.build(to, wanted));
        Vec3 pos = new Vec3(bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5);
        return new DimensionTransition(to, pos, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    /** Nearest existing mining portal near {@code around}; returns its lowest block. */
    public static Optional<BlockPos> findExisting(ServerLevel level, BlockPos around) {
        int minY = Math.max(level.getMinBuildHeight(), around.getY() - SEARCH_HEIGHT);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, around.getY() + SEARCH_HEIGHT);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(around.getX() + dx, y, around.getZ() + dz);
                    if (level.getBlockState(cursor).is(MiningPortalMod.MINING_PORTAL.get())) {
                        double dist = cursor.distSqr(around);
                        if (dist < bestDist) {
                            bestDist = dist;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        while (level.getBlockState(best.below()).is(MiningPortalMod.MINING_PORTAL.get())) {
            best = best.below();
        }
        return Optional.of(best);
    }
}
