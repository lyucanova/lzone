/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.item;

import com.lyucaNova.lzone.battle.Battle;
import com.lyucaNova.lzone.block.FlagPlacer;
import com.lyucaNova.lzone.block.ModBlocks;
import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ZoneFlagItem extends BlockItem {
    public ZoneFlagItem(Properties properties) {
        super(ModBlocks.FLAG_BASE.get(), properties);
    }

    @Nullable
    public static String zoneOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("zone") ? tag.getString("zone") : null;
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        Zone zone = null;

        if (!level.isClientSide && level instanceof ServerLevel sl) {
            if (player == null || !player.hasPermissions(2)) {
                if (player != null) player.displayClientMessage(Component.translatable("lzone.flag.admin_only"), true);
                return InteractionResult.FAIL;
            }
            String wanted = zoneOf(ctx.getItemInHand());
            var dim = sl.dimension().location();
            for (Zone z : Battle.getZones()) {
                if (wanted != null && !z.getName().equals(wanted)) continue;
                if (z.containsPos(dim, ctx.getClickedPos())) { zone = z; break; }
            }
            if (zone == null) {
                player.displayClientMessage(wanted != null
                        ? Component.translatable("lzone.flag.outside_zone", wanted)
                        : Component.translatable("lzone.flag.no_zone_here"), true);
                return InteractionResult.FAIL;
            }
            if (!FlagPlacer.hasRoom(sl, ctx.getClickedPos())) {
                player.displayClientMessage(Component.translatable("lzone.flag.no_room", FlagPlacer.POLES + 2), true);
                return InteractionResult.FAIL;
            }
        }

        InteractionResult result = super.place(ctx);
        if (result.consumesAction() && zone != null && level instanceof ServerLevel sl) {
            FlagPlacer.buildPole(sl, ctx.getClickedPos(), zone);
            if (player != null) player.displayClientMessage(Component.translatable("lzone.flag.placed", zone.getName()), true);
        }
        return result;
    }

    @Override
    public Component getName(ItemStack stack) {
        String zone = zoneOf(stack);
        return zone == null ? super.getName(stack) : Component.translatable("item.lzone.zone_flag_named", zone);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.lzone.zone_flag.tip1"));
        tip.add(Component.translatable("item.lzone.zone_flag.tip2"));
    }
}
