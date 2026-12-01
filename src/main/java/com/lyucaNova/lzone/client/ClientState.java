/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.network.SyncPacket;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;

import java.util.List;

public final class ClientState {
    public static boolean running = false;
    public static int redScore = 0;
    public static int blueScore = 0;
    public static int elapsedSeconds = 0;
    public static Team myTeam = Team.NONE;
    public static String redCountry = "russia";
    public static String blueCountry = "ukraine";
    public static int redColor = 0xE5484D;
    public static int blueColor = 0x3E9BFF;
    public static List<ZoneInfo> zones = List.of();
    public static List<SyncPacket.RosterEntry> roster = List.of();
    public static boolean ghostEnabled = false;
    public static int ghostSeconds = 60;
    public static List<com.lyucaNova.lzone.network.AlliesPacket.Ally> allies = List.of();

    private ClientState() {}

    public static void update(SyncPacket p) {
        Notifications.onSync(zones, p.zones);
        running = p.running;
        redScore = p.redScore;
        blueScore = p.blueScore;
        elapsedSeconds = p.elapsedSeconds;
        myTeam = p.myTeam;
        redCountry = p.redCountry;
        blueCountry = p.blueCountry;
        redColor = p.redColor;
        blueColor = p.blueColor;
        com.lyucaNova.lzone.client.hud.Ui.RED = 0xFF000000 | p.redColor;
        com.lyucaNova.lzone.client.hud.Ui.BLUE = 0xFF000000 | p.blueColor;
        zones = p.zones;
        roster = p.roster;
        ghostEnabled = p.ghostEnabled;
        ghostSeconds = p.ghostSeconds;
    }
}
