package com.miningportal;

import java.util.Optional;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Detects a rectangular portal frame (like the nether portal rules, but built from dirt).
 * Works purely on predicates so it can be unit tested without a world.
 */
public final class PortalShape {
    public static final int MIN_WIDTH = 2;
    public static final int MAX_WIDTH = 21;
    public static final int MIN_HEIGHT = 3;
    public static final int MAX_HEIGHT = 21;

    /** Lowest corner of the interior (smallest coordinate along the axis). */
    private final BlockPos bottomLeft;
    private final Direction.Axis axis;
    private final int width;
    private final int height;

    private PortalShape(BlockPos bottomLeft, Direction.Axis axis, int width, int height) {
        this.bottomLeft = bottomLeft;
        this.axis = axis;
        this.width = width;
        this.height = height;
    }

    public BlockPos bottomLeft() {
        return bottomLeft;
    }

    public Direction.Axis axis() {
        return axis;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public static Optional<PortalShape> find(BlockPos pos, Predicate<BlockPos> isFrame, Predicate<BlockPos> isEmpty) {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            Optional<PortalShape> shape = find(pos, axis, isFrame, isEmpty);
            if (shape.isPresent()) {
                return shape;
            }
        }
        return Optional.empty();
    }

    public static Optional<PortalShape> find(BlockPos pos, Direction.Axis axis, Predicate<BlockPos> isFrame,
                                             Predicate<BlockPos> isEmpty) {
        if (!isEmpty.test(pos)) {
            return Optional.empty();
        }
        Direction pos_ = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction neg = pos_.getOpposite();

        BlockPos cursor = pos;
        int steps = 0;
        while (isEmpty.test(cursor.below()) && steps++ <= MAX_HEIGHT) {
            cursor = cursor.below();
        }
        if (!isFrame.test(cursor.below())) {
            return Optional.empty();
        }

        steps = 0;
        while (isEmpty.test(cursor.relative(neg)) && steps++ <= MAX_WIDTH) {
            cursor = cursor.relative(neg);
        }
        if (!isFrame.test(cursor.relative(neg))) {
            return Optional.empty();
        }
        BlockPos bottomLeft = cursor;

        int width = 0;
        while (width <= MAX_WIDTH && isEmpty.test(bottomLeft.relative(pos_, width))) {
            width++;
        }
        if (width < MIN_WIDTH || width > MAX_WIDTH || !isFrame.test(bottomLeft.relative(pos_, width))) {
            return Optional.empty();
        }

        for (int i = 0; i < width; i++) {
            if (!isFrame.test(bottomLeft.below().relative(pos_, i))) {
                return Optional.empty();
            }
        }

        for (int h = 0; h <= MAX_HEIGHT; h++) {
            BlockPos rowStart = bottomLeft.above(h);
            int empty = 0;
            int frame = 0;
            for (int i = 0; i < width; i++) {
                BlockPos p = rowStart.relative(pos_, i);
                if (isEmpty.test(p)) {
                    empty++;
                } else if (isFrame.test(p)) {
                    frame++;
                }
            }
            if (empty == width) {
                // corners are not required, so the sides only matter on interior rows
                if (!isFrame.test(rowStart.relative(neg)) || !isFrame.test(rowStart.relative(pos_, width))) {
                    return Optional.empty();
                }
                continue;
            }
            if (frame == width && h >= MIN_HEIGHT) {
                return Optional.of(new PortalShape(bottomLeft, axis, width, h));
            }
            return Optional.empty();
        }
        return Optional.empty();
    }

    /** All interior positions, bottom row first. */
    public Iterable<BlockPos> interior() {
        Direction right = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        java.util.List<BlockPos> list = new java.util.ArrayList<>(width * height);
        for (int h = 0; h < height; h++) {
            for (int i = 0; i < width; i++) {
                list.add(bottomLeft.above(h).relative(right, i));
            }
        }
        return list;
    }
}
