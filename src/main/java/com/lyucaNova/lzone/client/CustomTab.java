/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.network.SyncPacket.RosterEntry;
import com.lyucaNova.lzone.team.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CustomTab {
    private static final int ROW = 11, GAP = 28, COL_W = 240;
    private static final int KILLS_X = 120, POINTS_X = 78;
    private static final int GOLD = 0xFFFFD166;
    private static final int OK = 0xFF3DD68C, DEAD = 0xFFFF5A5F, ASTRAL = 0xFFB28CFF, GREY = 0xFF9AA3AD;

    private CustomTab() {}

    public static boolean active(Minecraft mc) {
        return mc.player != null && mc.player.hasPermissions(2) && mc.options.keyPlayerList.isDown();
    }

    public static void render(GuiGraphics g, int w, int h) {
        List<RosterEntry> red = new ArrayList<>(), blue = new ArrayList<>(), other = new ArrayList<>();
        for (RosterEntry r : ClientState.roster) {
            (r.team() == Team.RED ? red : r.team() == Team.BLUE ? blue : other).add(r);
        }
        Comparator<RosterEntry> order = Comparator.comparingInt(RosterEntry::status).thenComparing(r -> r.name().toLowerCase());
        red.sort(order); blue.sort(order); other.sort(order);

        int total = COL_W * 2 + GAP;
        float k = TabFx.progress();
        int needRows = Math.max(Math.max(red.size(), blue.size()), 1) + (other.isEmpty() ? 0 : other.size() + 2);
        float fit = Math.min(1f, Math.min((w - 16f) / total, (h - 40f) / (44 + needRows * ROW)));
        fit = Math.max(0.5f, fit);
        int vw = Math.round(w / fit);
        g.pose().pushPose();
        g.pose().scale(fit, fit, 1f);
        g.pose().translate(0f, -(1f - k) * 16f, 0f);
        int x = (vw - total) / 2, y = 22;

        header(g, x, y, "RED", Ui.RED, red.size(), true);
        header(g, x + COL_W + GAP, y, "BLUE", Ui.BLUE, blue.size(), true);
        int rows = Math.max(red.size(), blue.size());
        list(g, x, y + 16, red, true);
        list(g, x + COL_W + GAP, y + 16, blue, true);

        if (!other.isEmpty()) {
            int ox = (vw - COL_W) / 2, oy = y + 16 + rows * ROW + 14;
            header(g, ox, oy, Ui.tr("lzone.tab.other"), GREY, other.size(), false);
            list(g, ox, oy + 16, other, false);
        }
        g.pose().popPose();
    }

    private static void header(GuiGraphics g, int x, int y, String title, int color, int count, boolean stats) {
        String n = String.valueOf(count);
        if (!stats) {
            int tw = Ui.widthScaled(title, 1.4f) + 6 + Ui.font().width(n);
            int tx = x + (COL_W - tw) / 2;
            Ui.textScaled(g, title, tx, y, color, 1.4f);
            Ui.text(g, n, tx + Ui.widthScaled(title, 1.4f) + 6, y + 3, 0xFF8A8F98);
            return;
        }
        Ui.textScaled(g, title, x, y, color, 1.4f);
        Ui.text(g, n, x + Ui.widthScaled(title, 1.4f) + 6, y + 3, 0xFF8A8F98);
        String k = Ui.tr("lzone.tab.kills"), p = Ui.tr("lzone.tab.points");
        Ui.textScaled(g, k, x + COL_W - KILLS_X - Ui.widthScaled(k, 0.75f), y + 4, 0xFF9AA3AD, 0.75f);
        Ui.textScaled(g, p, x + COL_W - POINTS_X - Ui.widthScaled(p, 0.75f), y + 4, 0xFF9AA3AD, 0.75f);
    }

    private static void list(GuiGraphics g, int x, int y, List<RosterEntry> list, boolean stats) {
        int ry = y;
        for (RosterEntry r : list) {
            int c = r.status() == 0 ? OK : r.status() == 1 ? DEAD : ASTRAL;
            Ui.text(g, Ui.fit(r.name(), stats ? COL_W - KILLS_X - 24 : COL_W - 80), x, ry, r.status() == 0 ? Ui.WHITE : GREY);
            if (stats) {
                Ui.rightAligned(g, String.valueOf(r.kills()), x + COL_W - KILLS_X, ry, r.kills() > 0 ? Ui.WHITE : GREY);
                Ui.rightAligned(g, String.valueOf(r.points()), x + COL_W - POINTS_X, ry, r.points() > 0 ? GOLD : GREY);
            }
            String st = r.status() == 0 ? Ui.tr("lzone.tab.alive") : r.status() == 1 ? Ui.tr("lzone.tab.dead")
                    : Ui.tr("lzone.tab.astral", Ui.time(r.ghostLeft()));
            Ui.rightAligned(g, st, x + COL_W, ry, c);
            ry += ROW;
        }
    }
}
