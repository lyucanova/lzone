/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.network;

import com.lyucaNova.lzone.client.ClientState;
import com.lyucaNova.lzone.team.Team;
import com.lyucaNova.lzone.zone.Zone;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

public class SyncPacket {
    public record ZoneInfo(String name, String dimension, Team owner, int control, boolean contested,
                           double minX, double minY, double minZ,
                           double maxX, double maxY, double maxZ,
                           int step, int points, int mode) {}

    public record RosterEntry(String uuid, String name, Team team, int status, int ghostLeft, int kills, int points) {}

    public final boolean running;
    public final int redScore;
    public final int blueScore;
    public final int elapsedSeconds;
    public final Team myTeam;
    public final String redCountry;
    public final String blueCountry;
    public final int redColor;
    public final int blueColor;
    public final List<ZoneInfo> zones;
    public final List<RosterEntry> roster;
    public final boolean ghostEnabled;
    public final int ghostSeconds;

    public SyncPacket(boolean running, int redScore, int blueScore, int elapsedSeconds, Team myTeam,
                      String redCountry, String blueCountry, int redColor, int blueColor,
                      List<ZoneInfo> zones, List<RosterEntry> roster,
                      boolean ghostEnabled, int ghostSeconds) {
        this.running = running;
        this.redScore = redScore;
        this.blueScore = blueScore;
        this.elapsedSeconds = elapsedSeconds;
        this.myTeam = myTeam;
        this.redCountry = redCountry;
        this.blueCountry = blueCountry;
        this.redColor = redColor;
        this.blueColor = blueColor;
        this.zones = zones;
        this.roster = roster;
        this.ghostEnabled = ghostEnabled;
        this.ghostSeconds = ghostSeconds;
    }

    public static SyncPacket build(boolean running, int red, int blue, int elapsed, Team myTeam,
                                   String redCountry, String blueCountry, int redColor, int blueColor,
                                   Collection<Zone> serverZones, List<RosterEntry> roster,
                                   boolean ghostEnabled, int ghostSeconds) {
        List<ZoneInfo> list = new ArrayList<>();
        for (Zone z : serverZones) {
            AABB b = z.getBox();
            list.add(new ZoneInfo(z.getName(), z.getDimension().toString(), z.getOwner(),
                    z.getControl(), z.isContested(),
                    b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ,
                    z.getCaptureStep(), z.getPoints(), z.getCaptureMode()));
        }
        return new SyncPacket(running, red, blue, elapsed, myTeam, redCountry, blueCountry, redColor, blueColor, list, roster, ghostEnabled, ghostSeconds);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(running);
        buf.writeInt(redScore);
        buf.writeInt(blueScore);
        buf.writeInt(elapsedSeconds);
        buf.writeByte(myTeam.ordinal());
        buf.writeUtf(redCountry);
        buf.writeUtf(blueCountry);
        buf.writeInt(redColor);
        buf.writeInt(blueColor);
        buf.writeVarInt(zones.size());
        for (ZoneInfo z : zones) {
            buf.writeUtf(z.name());
            buf.writeUtf(z.dimension());
            buf.writeByte(z.owner().ordinal());
            buf.writeInt(z.control());
            buf.writeBoolean(z.contested());
            buf.writeDouble(z.minX()); buf.writeDouble(z.minY()); buf.writeDouble(z.minZ());
            buf.writeDouble(z.maxX()); buf.writeDouble(z.maxY()); buf.writeDouble(z.maxZ());
            buf.writeInt(z.step());
            buf.writeInt(z.points());
            buf.writeInt(z.mode());
        }
        buf.writeVarInt(roster.size());
        for (RosterEntry r : roster) {
            buf.writeUtf(r.uuid());
            buf.writeUtf(r.name());
            buf.writeByte(r.team().ordinal());
            buf.writeByte(r.status());
            buf.writeVarInt(r.ghostLeft());
            buf.writeVarInt(r.kills());
            buf.writeVarInt(r.points());
        }
        buf.writeBoolean(ghostEnabled);
        buf.writeVarInt(ghostSeconds);
    }

    public static SyncPacket decode(FriendlyByteBuf buf) {
        boolean running = buf.readBoolean();
        int red = buf.readInt();
        int blue = buf.readInt();
        int elapsed = buf.readInt();
        Team myTeam = Team.fromId(buf.readByte());
        String redCountry = buf.readUtf();
        String blueCountry = buf.readUtf();
        int redColor = buf.readInt();
        int blueColor = buf.readInt();
        int count = buf.readVarInt();
        List<ZoneInfo> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new ZoneInfo(buf.readUtf(), buf.readUtf(), Team.fromId(buf.readByte()),
                    buf.readInt(), buf.readBoolean(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readInt(), buf.readInt(), buf.readInt()));
        }
        int rc = buf.readVarInt();
        List<RosterEntry> roster = new ArrayList<>();
        for (int i = 0; i < rc; i++) {
            roster.add(new RosterEntry(buf.readUtf(), buf.readUtf(), Team.fromId(buf.readByte()), buf.readByte(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));
        }
        boolean ghostEnabled = buf.readBoolean();
        int ghostSeconds = buf.readVarInt();
        return new SyncPacket(running, red, blue, elapsed, myTeam, redCountry, blueCountry, redColor, blueColor, list, roster, ghostEnabled, ghostSeconds);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientState.update(this));
        ctx.get().setPacketHandled(true);
    }
}
