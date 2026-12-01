/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.command;

import com.lyucaNova.lzone.battle.Battle;
import com.lyucaNova.lzone.team.Team;
import com.lyucaNova.lzone.zone.Zone;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.Collection;

public final class LZoneCommand {
    private LZoneCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lzone")
                .requires(src -> src.hasPermission(2))

                .then(Commands.literal("zone")
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .then(Commands.argument("pos1", BlockPosArgument.blockPos())
                                                .then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                                        .executes(ctx -> createZone(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "name"),
                                                                BlockPosArgument.getLoadedBlockPos(ctx, "pos1"),
                                                                BlockPosArgument.getLoadedBlockPos(ctx, "pos2")))))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> removeZone(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("list")
                                .executes(ctx -> listZones(ctx.getSource()))))

                .then(Commands.literal("team")
                        .then(Commands.literal("red")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(ctx -> setTeam(ctx.getSource(),
                                                EntityArgument.getPlayers(ctx, "players"), Team.RED))))
                        .then(Commands.literal("blue")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(ctx -> setTeam(ctx.getSource(),
                                                EntityArgument.getPlayers(ctx, "players"), Team.BLUE))))
                        .then(Commands.literal("none")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(ctx -> setTeam(ctx.getSource(),
                                                EntityArgument.getPlayers(ctx, "players"), Team.NONE)))))

                .then(Commands.literal("start").executes(ctx -> {
                    Battle.start(ctx.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    Battle.stop(ctx.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("tablet").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(
                            com.lyucaNova.lzone.item.ModItems.TABLET.get());
                    if (!p.addItem(stack)) p.drop(stack, false);
                    return 1;
                }))
                .then(Commands.literal("wand").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    net.minecraft.world.item.ItemStack wand = new net.minecraft.world.item.ItemStack(
                            com.lyucaNova.lzone.item.ModItems.WAND.get());
                    net.minecraft.world.item.ItemStack marker = new net.minecraft.world.item.ItemStack(
                            com.lyucaNova.lzone.item.ModItems.ZONE_MARKER.get(), 4);
                    if (!p.addItem(wand)) p.drop(wand, false);
                    if (!p.addItem(marker)) p.drop(marker, false);
                    return 1;
                }))
                .then(Commands.literal("random").executes(ctx -> {
                    int n = Battle.randomizeTeams(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("lzone.msg.randomized", n), true);
                    return n;
                }))
                .then(Commands.literal("flag")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "name");
                                    if (Battle.getZone(name) == null) {
                                        ctx.getSource().sendFailure(Component.literal("Зоны " + name + " нет"));
                                        return 0;
                                    }
                                    com.lyucaNova.lzone.battle.AdminActions.giveFlag(ctx.getSource().getPlayerOrException(), name);
                                    return 1;
                                })))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource()))));
    }

    private static int createZone(CommandSourceStack src, String name, BlockPos a, BlockPos b) {
        Zone overlap = Battle.findOverlap(src.getLevel().dimension().location(), a, b);
        if (overlap != null) {
            src.sendFailure(Component.translatable("lzone.msg.zone_overlap", overlap.getName()));
            return 0;
        }
        if (!Battle.createZone(name, src.getLevel().dimension().location(), a, b)) {
            src.sendFailure(Component.literal("Зона с именем " + name + " уже есть"));
            return 0;
        }
        Battle.syncAll(src.getServer());
        src.sendSuccess(() -> Component.literal("Зона " + name + " создана"), true);
        return 1;
    }

    private static int removeZone(CommandSourceStack src, String name) {
        if (!Battle.removeZone(name)) {
            src.sendFailure(Component.literal("Зоны " + name + " нет"));
            return 0;
        }
        Battle.syncAll(src.getServer());
        src.sendSuccess(() -> Component.literal("Зона " + name + " удалена"), true);
        return 1;
    }

    private static int listZones(CommandSourceStack src) {
        if (Battle.getZones().isEmpty()) {
            src.sendSuccess(() -> Component.literal("Зон пока нет"), false);
            return 0;
        }
        for (Zone z : Battle.getZones()) {
            src.sendSuccess(() -> Component.literal(
                    z.getName() + " — владелец: " + z.getOwner() + ", шкала: " + z.getControl()), false);
        }
        return Battle.getZones().size();
    }

    private static int setTeam(CommandSourceStack src, Collection<ServerPlayer> players, Team team) {
        for (ServerPlayer p : players) {
            Battle.setTeam(p.getUUID(), team);
        }
        Battle.syncAll(src.getServer());
        src.sendSuccess(() -> Component.literal("Команда " + team + ": игроков " + players.size()), true);
        return players.size();
    }

    private static int status(CommandSourceStack src) {
        src.sendSuccess(() -> Component.literal(
                (Battle.isRunning() ? "Идёт бой" : "Бой не идёт")
                        + " | Красные " + Battle.getRedScore()
                        + " : Синие " + Battle.getBlueScore()
                        + " | " + Battle.getElapsedSeconds() + " сек"), false);
        return 1;
    }
}
