/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.block;

import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

public final class FlagPlacer {
    public static final int POLES = 5;

    private FlagPlacer() {}

    public static boolean hasRoom(ServerLevel level, BlockPos base) {
        for (int i = 1; i <= POLES + 1; i++) {
            if (!level.getBlockState(base.above(i)).canBeReplaced()) return false;
        }
        return true;
    }

    public static void buildPole(ServerLevel level, BlockPos base, Zone zone) {
        for (int i = 1; i <= POLES; i++) {
            level.setBlock(base.above(i), ModBlocks.FLAG_POLE.get().defaultBlockState(), 3);
        }
        level.setBlock(base.above(POLES + 1), ModBlocks.FLAG_TOP.get().defaultBlockState(), 3);
        zone.setFlagPos(base.immutable());
    }

    public static Direction defaultFacing() { return Direction.EAST; }
}
