/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.battle;

import com.lyucaNova.lzone.country.Countries;
import com.lyucaNova.lzone.network.ModNetwork;
import com.lyucaNova.lzone.network.SyncPacket;
import com.lyucaNova.lzone.team.Team;
import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

public final class Battle {
    private static final Map<String, Zone> zones = new LinkedHashMap<>();
    private static final Map<UUID, Team> teams = new HashMap<>();
    private static boolean running = false;
    private static String redCountry = "russia";
    private static String blueCountry = "ukraine";
    private static int redColor = 0xE5484D;
    private static int blueColor = 0x3E9BFF;
    private static int redScore = 0;
    private static int blueScore = 0;
    private static int elapsedSeconds = 0;
    private static int tickCounter = 0;
    private static int allyTimer = 0;

    private Battle() {}

    private static BattleData data;

    public static void attach(MinecraftServer server) {
        data = server.overworld().getDataStorage().computeIfAbsent(BattleData::load, BattleData::new, BattleData.NAME);
        data.setDirty();
    }

    public static void detach() { data = null; }

    private static void markDirty() {
        if (data != null) data.setDirty();
    }

    public static void saveNbt(net.minecraft.nbt.CompoundTag tag) {
        tag.putString("redCountry", redCountry);
        tag.putString("blueCountry", blueCountry);
        tag.putInt("redColor", redColor);
        tag.putInt("blueColor", blueColor);
        tag.putBoolean("ghostEnabled", ghostEnabled);
        tag.putInt("ghostSeconds", ghostSeconds);

        net.minecraft.nbt.ListTag zoneList = new net.minecraft.nbt.ListTag();
        for (Zone z : zones.values()) {
            net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
            net.minecraft.world.phys.AABB b = z.getBox();
            t.putString("name", z.getName());
            t.putString("dim", z.getDimension().toString());
            t.putDouble("x1", b.minX); t.putDouble("y1", b.minY); t.putDouble("z1", b.minZ);
            t.putDouble("x2", b.maxX); t.putDouble("y2", b.maxY); t.putDouble("z2", b.maxZ);
            t.putInt("mode", z.getCaptureMode());
            t.putInt("step", z.getCaptureStep());
            t.putInt("points", z.getPoints());
            if (z.getFlagPos() != null) t.putLong("flag", z.getFlagPos().asLong());
            zoneList.add(t);
        }
        tag.put("zones", zoneList);

        net.minecraft.nbt.ListTag teamList = new net.minecraft.nbt.ListTag();
        for (var e : teams.entrySet()) {
            net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
            t.putUUID("id", e.getKey());
            t.putInt("team", e.getValue().ordinal());
            teamList.add(t);
        }
        tag.put("teams", teamList);
    }

    public static void loadNbt(net.minecraft.nbt.CompoundTag tag) {
        zones.clear();
        teams.clear();
        if (tag.contains("redCountry") && Countries.get(tag.getString("redCountry")) != null) redCountry = tag.getString("redCountry");
        if (tag.contains("blueCountry") && Countries.get(tag.getString("blueCountry")) != null) blueCountry = tag.getString("blueCountry");
        if (tag.contains("redColor")) redColor = tag.getInt("redColor");
        if (tag.contains("blueColor")) blueColor = tag.getInt("blueColor");
        ghostEnabled = tag.getBoolean("ghostEnabled");
        if (tag.contains("ghostSeconds")) ghostSeconds = Math.max(5, Math.min(300, tag.getInt("ghostSeconds")));

        for (net.minecraft.nbt.Tag raw : tag.getList("zones", 10)) {
            net.minecraft.nbt.CompoundTag t = (net.minecraft.nbt.CompoundTag) raw;
            net.minecraft.resources.ResourceLocation dim = net.minecraft.resources.ResourceLocation.tryParse(t.getString("dim"));
            if (dim == null) continue;
            Zone z = new Zone(t.getString("name"), dim, new net.minecraft.world.phys.AABB(
                    t.getDouble("x1"), t.getDouble("y1"), t.getDouble("z1"),
                    t.getDouble("x2"), t.getDouble("y2"), t.getDouble("z2")));
            z.setCaptureMode(t.getInt("mode"));
            z.setCaptureStep(Math.max(1, t.getInt("step")));
            z.setPoints(t.getInt("points"));
            if (t.contains("flag")) z.setFlagPos(net.minecraft.core.BlockPos.of(t.getLong("flag")));
            zones.put(z.getName(), z);
        }
        for (net.minecraft.nbt.Tag raw : tag.getList("teams", 10)) {
            net.minecraft.nbt.CompoundTag t = (net.minecraft.nbt.CompoundTag) raw;
            Team team = Team.fromId(t.getInt("team"));
            if (team != Team.NONE) teams.put(t.getUUID("id"), team);
        }
    }

    public static void start(MinecraftServer server) {
        resetMatch();
        running = true;
        broadcast(server, "Бой начался!");
        syncAll(server);
    }

    public static void stop(MinecraftServer server) {
        if (!running) return;
        running = false;
        cancelCaptures(null, null);
        GHOSTS.keySet().forEach(id -> pendingRevive.add(id));
        String result = redScore > blueScore ? "Победила сторона: " + countryName(Team.RED)
                : blueScore > redScore ? "Победила сторона: " + countryName(Team.BLUE) : "Ничья";
        broadcast(server, "Бой окончен. " + result + " (" + redScore + " : " + blueScore + ")");
        syncAll(server);
    }

    public static final int POINTS_KILL = 10, POINTS_CAPTURE = 25;
    private static final Map<UUID, int[]> STATS = new HashMap<>();

    private static int[] stats(UUID id) { return STATS.computeIfAbsent(id, k -> new int[2]); }

    public static void onPlayerKill(ServerPlayer killer, ServerPlayer victim) {
        if (!running || killer == victim) return;
        Team a = getTeam(killer.getUUID()), b = getTeam(victim.getUUID());
        if (a == Team.NONE || b == Team.NONE || a == b) return;
        int[] st = stats(killer.getUUID());
        st[0]++;
        st[1] += POINTS_KILL;
    }

    private static void awardCapture(ServerPlayer p) {
        stats(p.getUUID())[1] += POINTS_CAPTURE;
    }

    private static void resetMatch() {
        STATS.clear();
        redScore = 0;
        blueScore = 0;
        elapsedSeconds = 0;
        tickCounter = 0;
        for (Zone zone : zones.values()) zone.reset();
    }

    public static void clearAll() {
        zones.clear();
        teams.clear();
        running = false;
        CAPTURES.clear();
        GHOSTS.clear();
        resetMatch();
    }

    public static void setCountry(Team side, String countryId) {
        if (Countries.get(countryId) == null) return;
        if (side == Team.RED) redCountry = countryId;
        else if (side == Team.BLUE) blueCountry = countryId;
    }

    public static void setColor(Team side, int rgb) {
        if (side == Team.RED) redColor = rgb & 0xFFFFFF;
        else if (side == Team.BLUE) blueColor = rgb & 0xFFFFFF;
    }

    public static String getCountryId(Team side) {
        return side == Team.RED ? redCountry : side == Team.BLUE ? blueCountry : "";
    }

    public static String countryName(Team side) {
        var c = Countries.get(getCountryId(side));
        return c == null ? side.name() : c.name();
    }

    public static boolean createZone(String name, net.minecraft.resources.ResourceLocation dim,
                                     net.minecraft.core.BlockPos a, net.minecraft.core.BlockPos b) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1);
        return addZone(new Zone(name, dim, box));
    }

    public static Zone findOverlap(net.minecraft.resources.ResourceLocation dim,
                                   net.minecraft.core.BlockPos a, net.minecraft.core.BlockPos b) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1);
        for (Zone z : zones.values()) {
            if (z.getDimension().equals(dim) && z.getBox().intersects(box)) return z;
        }
        return null;
    }

    public static boolean addZone(Zone zone) {
        if (zones.containsKey(zone.getName())) return false;
        zones.put(zone.getName(), zone);
        return true;
    }

    public static boolean removeZone(String name) {
        return zones.remove(name) != null;
    }

    public static Collection<Zone> getZones() { return zones.values(); }
    public static Zone getZone(String name) { return zones.get(name); }

    public static void setTeam(UUID player, Team team) {
        if (team == Team.NONE) teams.remove(player);
        else teams.put(player, team);
    }

    public static Team getTeam(UUID player) {
        return teams.getOrDefault(player, Team.NONE);
    }

    public static void tick(MinecraftServer server) {
        if (++allyTimer >= 10) {
            allyTimer = 0;
            if (!teams.isEmpty()) sendAllies(server);
        }
        tickCaptures(server);
        tickGhosts(server);
        tickCounter++;
        if (tickCounter < 20) return;
        tickCounter = 0;
        if (running) secondUpdate(server);
        else syncAll(server);
    }

    private static void secondUpdate(MinecraftServer server) {
        elapsedSeconds++;

        for (Zone zone : zones.values()) {
            int red = 0;
            int blue = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!player.isAlive() || player.isSpectator()) continue;
                if (!zone.contains(player)) continue;
                Team team = getTeam(player.getUUID());
                if (team == Team.RED) red++;
                else if (team == Team.BLUE) blue++;
            }

            if (zone.getCaptureMode() == Zone.MODE_PRESENCE) {
                zone.setContested(red > 0 && blue > 0);
            } else {
                zone.setContested(false);
                red = 0;
                blue = 0;
            }

            Team capturer = Team.NONE;
            int count = 0;
            if (red > 0 && blue == 0) { capturer = Team.RED; count = red; }
            else if (blue > 0 && red == 0) { capturer = Team.BLUE; count = blue; }

            if (capturer != Team.NONE) {
                boolean changed = zone.applyCapture(capturer, count * zone.getCaptureStep());
                if (changed) {
                    announceOwner(server, zone);
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        if (p.isAlive() && !p.isSpectator() && zone.contains(p) && getTeam(p.getUUID()) == capturer) awardCapture(p);
                    }
                }
            }

            if (zone.getOwner() == Team.RED) redScore += zone.getPoints();
            else if (zone.getOwner() == Team.BLUE) blueScore += zone.getPoints();
        }

        syncAll(server);
    }

    private static void announceOwner(MinecraftServer server, Zone zone) {
        switch (zone.getOwner()) {
            case RED -> broadcast(server, countryName(Team.RED) + " захватили зону " + zone.getName());
            case BLUE -> broadcast(server, countryName(Team.BLUE) + " захватили зону " + zone.getName());
            default -> broadcast(server, "Зона " + zone.getName() + " стала нейтральной");
        }
    }

    private static void broadcast(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(Component.literal("[LZone] " + text), false);
    }

    private static void sendAllies(MinecraftServer server) {
        for (ServerPlayer receiver : server.getPlayerList().getPlayers()) {
            java.util.List<com.lyucaNova.lzone.network.AlliesPacket.Ally> list = new java.util.ArrayList<>();
            Team myTeam = getTeam(receiver.getUUID());
            if (myTeam != Team.NONE) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (getTeam(p.getUUID()) != myTeam || !p.isAlive() || p.isSpectator()) continue;
                    list.add(new com.lyucaNova.lzone.network.AlliesPacket.Ally(p.getGameProfile().getName(),
                            p.level().dimension().location().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot()));
                }
            }
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                    new com.lyucaNova.lzone.network.AlliesPacket(list));
        }
    }

    public static int randomizeTeams(MinecraftServer server) {
        java.util.List<ServerPlayer> all = new java.util.ArrayList<>(server.getPlayerList().getPlayers());
        java.util.Collections.shuffle(all);
        for (int i = 0; i < all.size(); i++) {
            teams.put(all.get(i).getUUID(), i % 2 == 0 ? Team.RED : Team.BLUE);
        }
        syncAll(server);
        sendAllies(server);
        return all.size();
    }

    private static final int CAPTURE_TICKS = 200;
    private static final double CAPTURE_RADIUS = 6.0;

    private static final class Capture {
        UUID player;
        String zone;
        Team team;
        int progress;
        int startControl;
        Team startOwner;
        net.minecraft.world.phys.Vec3 center;
    }

    private static final Map<String, Capture> CAPTURES = new HashMap<>();

    public static void clickCapture(ServerPlayer player, Zone zone, net.minecraft.core.BlockPos clicked) {
        Team team = getTeam(player.getUUID());
        if (zone.getCaptureMode() != Zone.MODE_CLICK) {
            player.displayClientMessage(Component.translatable("lzone.flag.mode_presence"), true);
            return;
        }
        if (!running) {
            player.displayClientMessage(Component.translatable("lzone.flag.not_running"), true);
            return;
        }
        if (team == Team.NONE) {
            player.displayClientMessage(Component.translatable("lzone.flag.no_team"), true);
            return;
        }
        if (zone.getOwner() == team && !CAPTURES.containsKey(zone.getName())) {
            player.displayClientMessage(Component.translatable("lzone.flag.already_yours"), true);
            return;
        }
        Capture active = CAPTURES.get(zone.getName());
        if (active != null) {
            if (!active.player.equals(player.getUUID())) {
                player.displayClientMessage(Component.translatable("lzone.flag.busy"), true);
            }
            return;
        }
        for (Capture c : CAPTURES.values()) {
            if (c.player.equals(player.getUUID())) return;
        }

        Capture c = new Capture();
        c.player = player.getUUID();
        c.zone = zone.getName();
        c.team = team;
        c.startControl = zone.getControl();
        c.startOwner = zone.getOwner();
        net.minecraft.core.BlockPos base = zone.getFlagPos() != null ? zone.getFlagPos() : clicked;
        c.center = net.minecraft.world.phys.Vec3.atCenterOf(base);
        CAPTURES.put(zone.getName(), c);
        player.displayClientMessage(Component.translatable("lzone.flag.started", zone.getName(),
                (int) CAPTURE_RADIUS, CAPTURE_TICKS / 20), true);
    }

    private static float captureControl(Capture c, float f, boolean[] lowering) {
        int target = c.team == Team.RED ? Zone.MAX_CONTROL : -Zone.MAX_CONTROL;
        int s0 = c.startControl;
        if (s0 == 0 || Integer.signum(s0) == Integer.signum(target)) return s0 + (target - s0) * f;
        float f1 = Math.abs(s0) / (Math.abs(s0) + (float) Zone.MAX_CONTROL);
        if (f < f1) { lowering[0] = true; return s0 * (1f - f / f1); }
        return target * (f - f1) / (1f - f1);
    }

    private static void tickCaptures(MinecraftServer server) {
        if (CAPTURES.isEmpty()) return;
        var it = CAPTURES.values().iterator();
        boolean changed = false;
        while (it.hasNext()) {
            Capture c = it.next();
            Zone zone = zones.get(c.zone);
            ServerPlayer p = server.getPlayerList().getPlayer(c.player);
            String why = null;
            if (zone == null || p == null || !running || zone.getCaptureMode() != Zone.MODE_CLICK) why = "";
            else if (!p.isAlive() || p.isSpectator() || getTeam(p.getUUID()) != c.team) why = "lzone.flag.cancelled_dead";
            else if (p.position().distanceToSqr(c.center) > CAPTURE_RADIUS * CAPTURE_RADIUS) why = "lzone.flag.cancelled_left";

            if (why != null) {
                it.remove();
                if (zone != null) zone.restore(c.startControl, c.startOwner);
                if (p != null && !why.isEmpty()) p.displayClientMessage(Component.translatable(why), true);
                changed = true;
                continue;
            }

            c.progress++;
            if (c.progress >= CAPTURE_TICKS) {
                it.remove();
                if (zone.captureFully(c.team)) announceOwner(server, zone);
                awardCapture(p);
                p.displayClientMessage(Component.translatable("lzone.flag.captured", zone.getName()), true);
                changed = true;
            } else if (c.progress % 4 == 0) {
                float f = c.progress / (float) CAPTURE_TICKS;
                boolean[] lowering = {false};
                zone.setControlRaw(Math.round(captureControl(c, f, lowering)));
                int pct = Math.round(f * 100), filled = pct / 10;
                String bar = "\u25AE".repeat(filled) + "\u25AF".repeat(10 - filled);
                p.displayClientMessage(Component.translatable(lowering[0] ? "lzone.flag.lowering" : "lzone.flag.progress",
                        zone.getName(), bar, pct), true);
                changed = true;
            }
        }
        if (changed) syncAll(server);
    }

    private static void cancelCaptures(MinecraftServer server, UUID onlyPlayer) {
        if (CAPTURES.isEmpty()) return;
        var it = CAPTURES.values().iterator();
        while (it.hasNext()) {
            Capture c = it.next();
            if (onlyPlayer != null && !c.player.equals(onlyPlayer)) continue;
            it.remove();
            Zone z = zones.get(c.zone);
            if (z != null) z.restore(c.startControl, c.startOwner);
        }
        if (server != null) syncAll(server);
    }

    private static boolean ghostEnabled = false;
    private static int ghostSeconds = 60;

    private record Ghost(net.minecraft.world.level.GameType previous, long reviveTick) {}

    private static final Map<UUID, Ghost> GHOSTS = new HashMap<>();

    public static void setGhost(boolean enabled, int seconds) {
        ghostEnabled = enabled;
        ghostSeconds = Math.max(5, Math.min(300, seconds <= 0 ? ghostSeconds : seconds));
        if (!enabled) GHOSTS.keySet().forEach(id -> pendingRevive.add(id));
    }

    private static final Set<UUID> pendingRevive = new HashSet<>();

    public static boolean isGhostEnabled() { return ghostEnabled; }
    public static int getGhostSeconds() { return ghostSeconds; }

    public static boolean tryGhost(ServerPlayer p) {
        if (!ghostEnabled || !running || getTeam(p.getUUID()) == Team.NONE || GHOSTS.containsKey(p.getUUID())) return false;
        MinecraftServer server = p.server;
        GHOSTS.put(p.getUUID(), new Ghost(p.gameMode.getGameModeForPlayer(), server.getTickCount() + ghostSeconds * 20L));
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        p.displayClientMessage(Component.translatable("lzone.ghost.died", ghostSeconds), false);
        syncAll(server);
        return true;
    }

    private static void tickGhosts(MinecraftServer server) {
        if (GHOSTS.isEmpty() && pendingRevive.isEmpty()) return;
        long now = server.getTickCount();
        List<UUID> done = new ArrayList<>(pendingRevive);
        pendingRevive.clear();
        for (var e : GHOSTS.entrySet()) {
            if (now >= e.getValue().reviveTick()) done.add(e.getKey());
            else if (now % 20 == 0) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p != null) p.displayClientMessage(Component.translatable("lzone.ghost.countdown",
                        (int) Math.ceil((e.getValue().reviveTick() - now) / 20.0)), true);
            }
        }
        for (UUID id : done) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) revive(p);
            else GHOSTS.remove(id);
        }
    }

    public static void revive(ServerPlayer p) {
        Ghost g = GHOSTS.remove(p.getUUID());
        if (g == null) return;
        net.minecraft.world.level.GameType back = g.previous() == net.minecraft.world.level.GameType.SPECTATOR
                ? net.minecraft.world.level.GameType.SURVIVAL : g.previous();
        net.minecraft.server.level.ServerLevel level = p.server.getLevel(p.getRespawnDimension());
        if (level == null) level = p.server.overworld();
        net.minecraft.core.BlockPos pos = p.getRespawnPosition();
        if (pos == null) pos = level.getSharedSpawnPos();
        p.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.setGameMode(back);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.fallDistance = 0;
        p.displayClientMessage(Component.translatable("lzone.ghost.revived"), true);
        syncAll(p.server);
    }

    public static void onLogout(ServerPlayer p) {
        if (GHOSTS.containsKey(p.getUUID())) {
            Ghost g = GHOSTS.remove(p.getUUID());
            p.setGameMode(g.previous() == net.minecraft.world.level.GameType.SPECTATOR
                    ? net.minecraft.world.level.GameType.SURVIVAL : g.previous());
        }
        cancelCaptures(p.server, p.getUUID());
    }

    public static void syncAll(MinecraftServer server) {
        markDirty();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncTo(player);
        }
    }

    public static void syncTo(ServerPlayer player) {
        java.util.List<SyncPacket.RosterEntry> roster = new java.util.ArrayList<>();
        long now = player.server.getTickCount();
        for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
            Ghost g = GHOSTS.get(p.getUUID());
            int status = g != null ? 2 : (!p.isAlive() || p.isDeadOrDying()) ? 1 : 0;
            int left = g == null ? 0 : (int) Math.max(0, Math.ceil((g.reviveTick() - now) / 20.0));
            int[] st = STATS.get(p.getUUID());
            roster.add(new SyncPacket.RosterEntry(p.getUUID().toString(), p.getGameProfile().getName(), getTeam(p.getUUID()),
                    status, left, st == null ? 0 : st[0], st == null ? 0 : st[1]));
        }
        SyncPacket packet = SyncPacket.build(running, redScore, blueScore, elapsedSeconds,
                getTeam(player.getUUID()), redCountry, blueCountry, redColor, blueColor, zones.values(), roster,
                ghostEnabled, ghostSeconds);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static boolean isRunning() { return running; }
    public static int getRedScore() { return redScore; }
    public static int getBlueScore() { return blueScore; }
    public static int getElapsedSeconds() { return elapsedSeconds; }
}
