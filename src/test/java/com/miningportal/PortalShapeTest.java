package com.miningportal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class PortalShapeTest {
    /** Builds a frame (no corners) with the interior's bottom-left at the origin, along the given axis. */
    private static Set<BlockPos> frame(Direction.Axis axis, int width, int height) {
        Direction right = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Set<BlockPos> frame = new HashSet<>();
        for (int i = 0; i < width; i++) {
            frame.add(BlockPos.ZERO.below().relative(right, i));
            frame.add(BlockPos.ZERO.above(height).relative(right, i));
        }
        for (int h = 0; h < height; h++) {
            frame.add(BlockPos.ZERO.above(h).relative(right.getOpposite()));
            frame.add(BlockPos.ZERO.above(h).relative(right, width));
        }
        return frame;
    }

    private static java.util.Optional<PortalShape> find(Set<BlockPos> frame, BlockPos from) {
        return PortalShape.find(from, frame::contains, p -> !frame.contains(p));
    }

    @Test
    void detectsStandardFrameOnBothAxes() {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            var shape = find(frame(axis, 2, 3), BlockPos.ZERO.above()).orElseThrow();
            assertEquals(axis, shape.axis());
            assertEquals(2, shape.width());
            assertEquals(3, shape.height());
            assertEquals(BlockPos.ZERO, shape.bottomLeft());
            int count = 0;
            for (BlockPos ignored : shape.interior()) {
                count++;
            }
            assertEquals(6, count);
        }
    }

    @Test
    void detectsLargestAllowedFrame() {
        var shape = find(frame(Direction.Axis.X, 21, 21), new BlockPos(10, 10, 0)).orElseThrow();
        assertEquals(21, shape.width());
        assertEquals(21, shape.height());
    }

    @Test
    void rejectsTooSmallAndTooLargeFrames() {
        assertTrue(find(frame(Direction.Axis.X, 1, 3), BlockPos.ZERO).isEmpty());
        assertTrue(find(frame(Direction.Axis.X, 2, 2), BlockPos.ZERO).isEmpty());
        assertTrue(find(frame(Direction.Axis.X, 22, 3), BlockPos.ZERO).isEmpty());
        assertTrue(find(frame(Direction.Axis.X, 2, 22), BlockPos.ZERO).isEmpty());
    }

    @Test
    void rejectsIncompleteFrames() {
        for (BlockPos missing : frame(Direction.Axis.X, 2, 3)) {
            Set<BlockPos> frame = frame(Direction.Axis.X, 2, 3);
            frame.remove(missing);
            assertFalse(find(frame, BlockPos.ZERO).isPresent(), "frame without " + missing);
        }
    }

    @Test
    void rejectsObstructedInterior() {
        Set<BlockPos> frame = frame(Direction.Axis.X, 2, 3);
        Set<BlockPos> blocked = new HashSet<>(frame);
        blocked.add(new BlockPos(0, 1, 0));
        // interior block that is neither frame nor empty
        var shape = PortalShape.find(BlockPos.ZERO, frame::contains, p -> !blocked.contains(p));
        assertTrue(shape.isEmpty());
    }

    @Test
    void startingPositionInsideInteriorDoesNotMatter() {
        Set<BlockPos> frame = frame(Direction.Axis.X, 3, 4);
        for (BlockPos start : new BlockPos[] {new BlockPos(0, 0, 0), new BlockPos(2, 3, 0), new BlockPos(1, 2, 0)}) {
            assertEquals(BlockPos.ZERO, find(frame, start).orElseThrow().bottomLeft());
        }
    }

    @Test
    void startingOnAFrameBlockFindsNothing() {
        assertTrue(find(frame(Direction.Axis.X, 2, 3), BlockPos.ZERO.below()).isEmpty());
    }
}
