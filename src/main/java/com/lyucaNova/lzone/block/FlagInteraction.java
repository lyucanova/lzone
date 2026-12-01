/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.block;

import com.lyucaNova.lzone.battle.Battle;
import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

final class FlagInteraction {
    private FlagInteraction() {}

    static InteractionResult use(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

        var dim = level.dimension().location();
        for (Zone zone : Battle.getZones()) {
            if (zone.containsPos(dim, pos)) {
                Battle.clickCapture(sp, zone, pos);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }
}
