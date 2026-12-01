/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.battle;

import com.lyucaNova.lzone.country.Countries;
import com.lyucaNova.lzone.network.AdminPacket;
import com.lyucaNova.lzone.team.Team;
import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import com.lyucaNova.lzone.item.ModItems;
import com.lyucaNova.lzone.item.WandItem;

import java.util.UUID;

public final class AdminActions {
    private static final int MAX_ZONE_SIDE = 512;

    private AdminActions() {}

    public static void handle(ServerPlayer player, AdminPacket pk) {
        if (!player.hasPermissions(2)) return;
        MinecraftServer server = player.server;

        switch (pk.action) {
            case START -> Battle.start(server);
            case STOP -> Battle.stop(server);

            case RANDOMIZE_TEAMS -> {
                int n = Battle.randomizeTeams(server);
                say(player, Component.translatable("lzone.msg.randomized", n));
            }

            case SET_GHOST -> {
                Battle.setGhost(pk.s1.equals("on"), pk.n[0]);
                Battle.syncAll(server);
            }

            case RESIZE_SELECTION -> {
                ItemStack held = player.getMainHandItem();
                if (!(held.getItem() instanceof WandItem)) return;
                if (pk.n[0] < 0 || pk.n[0] > 5) return;
                WandItem.resizeSelection(held, pk.n[0], pk.n[1] > 0 ? 1 : -1);
            }

            case SET_COUNTRY -> {
                Team side = pk.s1.equals("red") ? Team.RED : pk.s1.equals("blue") ? Team.BLUE : Team.NONE;
                if (side == Team.NONE || Countries.get(pk.s2) == null) return;
                Battle.setCountry(side, pk.s2);
                Battle.syncAll(server);
            }

            case SET_TEAM -> {
                UUID id;
                try { id = UUID.fromString(pk.s1); } catch (IllegalArgumentException e) { return; }
                Team team = pk.s2.equals("red") ? Team.RED : pk.s2.equals("blue") ? Team.BLUE : Team.NONE;
                Battle.setTeam(id, team);
                Battle.syncAll(server);
            }

            case CREATE_ZONE -> {
                if (!pk.s1.matches("[\\p{L}\\p{N}_-]{1,16}")) { say(player, "Имя зоны: буквы (в том числе русские), цифры, _ и - (до 16 символов)"); return; }
                BlockPos a = new BlockPos(pk.n[0], pk.n[1], pk.n[2]);
                BlockPos b = new BlockPos(pk.n[3], pk.n[4], pk.n[5]);
                if (Math.abs(a.getX() - b.getX()) >= MAX_ZONE_SIDE || Math.abs(a.getY() - b.getY()) >= MAX_ZONE_SIDE
                        || Math.abs(a.getZ() - b.getZ()) >= MAX_ZONE_SIDE) {
                    say(player, "Зона слишком большая (максимум " + MAX_ZONE_SIDE + " блоков по стороне)");
                    return;
                }
                Zone overlap = Battle.findOverlap(player.level().dimension().location(), a, b);
                if (overlap != null) {
                    say(player, Component.translatable("lzone.msg.zone_overlap", overlap.getName()));
                    return;
                }
                if (!Battle.createZone(pk.s1, player.level().dimension().location(), a, b)) {
                    say(player, "Зона " + pk.s1 + " уже существует");
                    return;
                }
                Battle.syncAll(server);
                say(player, "Зона " + pk.s1 + " создана");
                for (net.minecraft.world.InteractionHand hand : net.minecraft.world.InteractionHand.values()) {
                    ItemStack held = player.getItemInHand(hand);
                    if (held.getItem() instanceof WandItem) WandItem.clearSelection(held);
                }
                if (pk.s2.equals("flag")) giveFlag(player, pk.s1);
            }

            case REMOVE_ZONE -> {
                if (Battle.removeZone(pk.s1)) {
                    Battle.syncAll(server);
                    say(player, "Зона " + pk.s1 + " удалена");
                }
            }

            case SET_COLOR -> {
                Team side = pk.s1.equals("red") ? Team.RED : pk.s1.equals("blue") ? Team.BLUE : Team.NONE;
                if (side == Team.NONE) return;
                Battle.setColor(side, pk.n[0]);
                Battle.syncAll(server);
            }

            case RESIZE_ZONE -> {
                Zone zone = Battle.getZone(pk.s1);
                if (zone == null || pk.n[0] < 0 || pk.n[0] > 5) return;
                int delta = pk.n[1] > 0 ? 1 : -1;
                if (zone.resizeFace(pk.n[0], delta)) {
                    Battle.syncAll(server);
                } else {
                    say(player, "Зона не может быть меньше 1 блока или больше " + MAX_ZONE_SIDE);
                }
            }

            case GIVE_FLAG -> {
                if (Battle.getZone(pk.s1) == null) return;
                giveFlag(player, pk.s1);
            }

            case UPDATE_ZONE -> {
                Zone zone = Battle.getZone(pk.s1);
                if (zone == null) return;
                zone.setCaptureStep(Math.max(1, Math.min(100, pk.n[0])));
                zone.setPoints(Math.max(0, Math.min(100, pk.n[1])));
                zone.setCaptureMode(pk.n[2]);
                Battle.syncAll(server);
                say(player, "Настройки зоны " + pk.s1 + " сохранены");
            }
        }
    }

    public static void giveFlag(ServerPlayer player, String zoneName) {
        ItemStack stack = new ItemStack(ModItems.FLAG_BASE.get());
        stack.getOrCreateTag().putString("zone", zoneName);
        if (!player.addItem(stack)) player.drop(stack, false);
        player.sendSystemMessage(Component.translatable("lzone.msg.flag_given", zoneName));
    }

    private static void say(ServerPlayer p, Component text) {
        p.sendSystemMessage(Component.literal("[LZone] ").append(text));
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("[LZone] " + text));
    }
}
