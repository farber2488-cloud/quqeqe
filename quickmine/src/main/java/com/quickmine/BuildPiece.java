package com.quickmine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Building pieces on a 3x3 grid, similar to the Rust building plan.
 * Every piece snaps to a world grid of 3 blocks, so neighbouring pieces always line up.
 */
public enum BuildPiece {
    /** 3x3 foundation or floor tile. */
    FLOOR("floor"),
    /** 3 wide, 3 high wall. */
    WALL("wall"),
    /** Wall with a 1x2 doorway in the middle. */
    DOORWAY("doorway"),
    /** Wall with a 1x1 window opening in the middle. */
    WINDOW("window");

    private final String key;

    BuildPiece(String key) {
        this.key = key;
    }

    public String translationKey() {
        return "quickmine.piece." + key;
    }

    public static BuildPiece byIndex(int index) {
        BuildPiece[] all = values();
        return all[Math.floorMod(index, all.length)];
    }

    /**
     * @param base   the block position next to the clicked face (where a normal block would be placed)
     * @param facing horizontal direction the player is looking at
     */
    public List<BlockPos> shape(BlockPos base, Direction facing) {
        List<BlockPos> out = new ArrayList<>();

        if (this == FLOOR) {
            int x0 = Math.floorDiv(base.getX(), 3) * 3;
            int z0 = Math.floorDiv(base.getZ(), 3) * 3;
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    out.add(new BlockPos(x0 + dx, base.getY(), z0 + dz));
                }
            }
            return out;
        }

        // Walls: the wall plane is perpendicular to the direction the player is looking at.
        boolean spanX = facing.getAxis() == Direction.Axis.Z;
        int span = spanX ? base.getX() : base.getZ();
        int perp = spanX ? base.getZ() : base.getX();

        int spanStart = Math.floorDiv(span, 3) * 3;
        int perpCell = Math.floorDiv(perp, 3) * 3;
        int local = Math.floorMod(perp, 3);

        // Put the wall on the edge of its 3x3 cell, like Rust does. In the middle row, use the far edge.
        int edge;
        if (local == 0) {
            edge = 0;
        } else if (local == 2) {
            edge = 2;
        } else {
            edge = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 2 : 0;
        }
        int perpPos = perpCell + edge;

        for (int i = 0; i < 3; i++) {
            for (int h = 0; h < 3; h++) {
                if (this == DOORWAY && i == 1 && h < 2) continue;
                if (this == WINDOW && i == 1 && h == 1) continue;
                int x = spanX ? spanStart + i : perpPos;
                int z = spanX ? perpPos : spanStart + i;
                out.add(new BlockPos(x, base.getY() + h, z));
            }
        }
        return out;
    }
}
