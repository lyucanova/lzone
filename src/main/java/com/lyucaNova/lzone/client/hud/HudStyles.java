/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.hud;

import com.lyucaNova.lzone.client.ClientState;
import com.lyucaNova.lzone.client.TabFx;
import com.lyucaNova.lzone.client.ClientSettings;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public final class HudStyles {
    private HudStyles() {}

    public static final String[] NAMES = {
            "Выключен",
            "1. Классика (верхняя панель)",
            "2. Battlefield (плитки зон)",
            "3. Перетягивание каната",
            "4. Список зон слева",
            "5. Минимал (просто текст)",
            "6. Боссбары зон",
            "7. Карточка справа внизу",
            "8. Прицел захвата",
            "9. Табло справа",
            "10. Радар зон"
    };

    public static void render(GuiGraphics g, int w, int h) {
        int style = ClientSettings.hudStyle;
        if (style == 0) return;
        if (ClientState.zones.isEmpty()) {
            Ui.centered(g, Ui.tr("lzone.hud.no_zones"), w / 2, 8, Ui.DIM);
            return;
        }
        float tab = TabFx.progress();
        if (tab > 0.985f) return;
        g.pose().pushPose();
        g.pose().translate(0f, -tab * tab * 96f, 0f);
        switch (style) {
            case 1 -> s1(g, w, h);
            case 2 -> s2(g, w, h);
            case 3 -> s3(g, w, h);
            case 4 -> s4(g, w, h);
            case 5 -> s5(g, w, h);
            case 6 -> s6(g, w, h);
            case 7 -> s7(g, w, h);
            case 8 -> s8(g, w, h);
            case 9 -> s9(g, w, h);
            case 10 -> s10(g, w, h);
            default -> { }
        }
        g.pose().popPose();
    }

    private static List<ZoneInfo> zones() { return ClientState.zones; }
    private static String red() { return String.valueOf(ClientState.redScore); }
    private static String blue() { return String.valueOf(ClientState.blueScore); }

    private static void s1(GuiGraphics g, int w, int h) {
        int pw = 240, ph = 26, x = (w - pw) / 2, y = 6;
        Ui.panel(g, x, y, pw, ph);
        g.fill(x, y, x + 4, y + ph, Ui.RED);
        g.fill(x + pw - 4, y, x + pw, y + ph, Ui.BLUE);
        Ui.textScaled(g, red(), x + 14, y + 8, Ui.RED, 1.6f);
        Ui.textScaled(g, blue(), x + pw - 14 - Ui.widthScaled(blue(), 1.6f), y + 8, Ui.BLUE, 1.6f);
        Ui.centered(g, Ui.time(ClientState.elapsedSeconds), x + pw / 2, y + 9, Ui.WHITE);
        Ui.flag(g, ClientState.redCountry, x - 28, y + 5, 24);
        Ui.flag(g, ClientState.blueCountry, x + pw + 4, y + 5, 24);

        int n = zones().size(), size = 14, gap = 4;
        int rx = (w - (n * size + (n - 1) * gap)) / 2;
        for (int i = 0; i < n; i++) Ui.chip(g, rx + i * (size + gap), y + ph + 4, size, zones().get(i));
    }

    private static void s2(GuiGraphics g, int w, int h) {
        int n = zones().size(), size = 24, gap = 8;
        int total = n * size + (n - 1) * gap;
        int x0 = (w - total) / 2, y = 8;
        for (int i = 0; i < n; i++) {
            ZoneInfo z = zones().get(i);
            int x = x0 + i * (size + gap);
            Ui.chip(g, x, y, size, z);
            Ui.bar(g, x, y + size + 2, size, 3, Math.abs(z.control()) / 100f, Ui.zoneColor(z));
        }
        int rx = x0 - 14 - Ui.widthScaled(red(), 1.5f), bx = x0 + total + 14;
        Ui.textScaled(g, red(), rx, y + 2, Ui.RED, 1.5f);
        Ui.textScaled(g, blue(), bx, y + 2, Ui.BLUE, 1.5f);
        Ui.flag(g, ClientState.redCountry, rx, y + 16, 21);
        Ui.flag(g, ClientState.blueCountry, bx, y + 16, 21);
        Ui.centered(g, Ui.time(ClientState.elapsedSeconds), w / 2, y + size + 8, Ui.DIM);
    }

    private static void s3(GuiGraphics g, int w, int h) {
        int bw = 260, bh = 10, x = (w - bw) / 2, y = 12;
        int total = ClientState.redScore + ClientState.blueScore;
        float frac = total == 0 ? 0.5f : (float) ClientState.redScore / total;
        int split = x + Math.round(bw * frac);

        Ui.flag(g, ClientState.redCountry, x - 32, y - 4, 27);
        Ui.flag(g, ClientState.blueCountry, x + bw + 5, y - 4, 27);
        Ui.rounded(g, x - 2, y - 2, bw + 4, bh + 4, Ui.PANEL);
        g.fill(x, y, split, y + bh, Ui.RED);
        g.fill(split, y, x + bw, y + bh, Ui.BLUE);
        g.fill(split - 1, y - 4, split + 1, y + bh + 4, Ui.WHITE);

        Ui.text(g, red(), x, y + bh + 5, Ui.RED);
        Ui.rightAligned(g, blue(), x + bw, y + bh + 5, Ui.BLUE);
        Ui.centered(g, Ui.time(ClientState.elapsedSeconds), w / 2, y + bh + 5, Ui.WHITE);
    }

    private static void s4(GuiGraphics g, int w, int h) {
        int n = zones().size(), pw = 150, rowH = 20;
        int ph = 30 + n * rowH + 4, x = 8, y = Math.max(120, (h - ph) / 2);
        Ui.panel(g, x, y, pw, ph);
        Ui.text(g, red(), x + 8, y + 6, Ui.RED);
        Ui.centered(g, Ui.time(ClientState.elapsedSeconds), x + pw / 2, y + 6, Ui.WHITE);
        Ui.rightAligned(g, blue(), x + pw - 8, y + 6, Ui.BLUE);
        g.fill(x + 6, y + 19, x + pw - 6, y + 20, 0x40FFFFFF);

        for (int i = 0; i < n; i++) {
            ZoneInfo z = zones().get(i);
            int ry = y + 24 + i * rowH;
            Ui.chip(g, x + 6, ry, 14, z);
            Ui.text(g, z.name(), x + 26, ry + 3, Ui.WHITE);
            Ui.centerBar(g, x + 60, ry + 5, pw - 68, 5, z.control());
        }
    }

    private static void s5(GuiGraphics g, int w, int h) {
        int x = 8, y = 8;
        String rn = Ui.teamName(Team.RED) + " ", bn = " " + Ui.teamName(Team.BLUE);
        Ui.text(g, rn, x, y, Ui.RED);
        x += Ui.font().width(rn);
        Ui.text(g, red() + " : " + blue(), x, y, Ui.WHITE);
        x += Ui.font().width(red() + " : " + blue());
        Ui.text(g, bn, x, y, Ui.BLUE);

        Ui.text(g, "Время " + Ui.time(ClientState.elapsedSeconds), 8, y + 12, Ui.DIM);

        int cx = 8;
        for (ZoneInfo z : zones()) {
            Ui.chip(g, cx, y + 26, 10, z);
            cx += 13;
        }
    }

    private static void s6(GuiGraphics g, int w, int h) {
        int bw = 182, x = (w - bw) / 2, y = 6;
        for (int i = 0; i < zones().size(); i++) {
            ZoneInfo z = zones().get(i);
            int ry = y + i * 20;
            String label = z.name() + (z.contested() ? "  — ОСПАРИВАЕТСЯ" : "");
            Ui.centered(g, label, w / 2, ry, Ui.zoneColor(z));
            Ui.centerBar(g, x, ry + 10, bw, 6, z.control());
        }
        int by = y + zones().size() * 20 + 2;
        Ui.centered(g, ClientState.redScore + "  |  " + Ui.time(ClientState.elapsedSeconds) + "  |  " + ClientState.blueScore,
                w / 2, by, Ui.WHITE);
    }

    private static void s7(GuiGraphics g, int w, int h) {
        int n = zones().size();
        int pw = Math.max(110, n * 17 + 14), ph = 52, x = w - pw - 8, y = h - ph - 30;
        Ui.panel(g, x, y, pw, ph);
        Ui.flag(g, ClientState.redCountry, x + 8, y + 5, 15);
        Ui.text(g, red(), x + 28, y + 6, Ui.RED);
        Ui.flag(g, ClientState.blueCountry, x + 8, y + 18, 15);
        Ui.text(g, blue(), x + 28, y + 19, Ui.BLUE);
        Ui.rightAligned(g, Ui.time(ClientState.elapsedSeconds), x + pw - 8, y + 6, Ui.DIM);
        for (int i = 0; i < n; i++) Ui.chip(g, x + 8 + i * 17, y + 32, 14, zones().get(i));
    }

    private static void s8(GuiGraphics g, int w, int h) {
        Ui.text(g, red() + " : " + blue() + "   " + Ui.time(ClientState.elapsedSeconds), 8, 8, Ui.WHITE);

        ZoneInfo z = Ui.currentZone();
        if (z == null) {
            Ui.centered(g, "Подойди к зоне, чтобы начать захват", w / 2, h / 2 + 50, Ui.DIM);
            return;
        }
        int bw = 200, x = (w - bw) / 2, y = h / 2 + 62;
        Ui.centered(g, "ЗОНА " + z.name(), w / 2, y - 22, Ui.WHITE);
        int pct = Math.abs(z.control());
        String state;
        if (z.contested()) state = (System.currentTimeMillis() / 400) % 2 == 0 ? "ОСПАРИВАЕТСЯ!" : "";
        else if (z.owner() != Team.NONE) state = "Удерживают: " + Ui.teamName(z.owner());
        else state = z.control() == 0 ? "Нейтральная" : "Захватывают: " + Ui.teamName(z.control() > 0 ? Team.RED : Team.BLUE);
        Ui.centered(g, state, w / 2, y - 11, Ui.zoneColor(z));
        Ui.bar(g, x, y, bw, 10, pct / 100f, Ui.zoneColor(z));
        g.renderOutline(x - 1, y - 1, bw + 2, 12, 0xAA000000);
        Ui.centered(g, pct + "%", w / 2, y + 2, Ui.WHITE);
    }

    private static void s9(GuiGraphics g, int w, int h) {
        int n = zones().size(), pw = 150, ph = 58 + n * 12 + 16;
        int x = w - pw - 8, y = Math.max(Ui.rightReserved(), (h - ph) / 2);
        Ui.panel(g, x, y, pw, ph);

        int colW = pw / 2;
        g.fill(x + 1, y + 1, x + colW, y + 16, Ui.alpha(Ui.RED, 0x90));
        g.fill(x + colW, y + 1, x + pw - 1, y + 16, Ui.alpha(Ui.BLUE, 0x90));
        Ui.centered(g, Ui.teamName(Team.RED), x + colW / 2, y + 4, Ui.WHITE);
        Ui.centered(g, Ui.teamName(Team.BLUE), x + colW + colW / 2, y + 4, Ui.WHITE);
        Ui.textScaled(g, red(), x + (colW - Ui.widthScaled(red(), 1.6f)) / 2, y + 22, Ui.RED, 1.6f);
        Ui.textScaled(g, blue(), x + colW + (colW - Ui.widthScaled(blue(), 1.6f)) / 2, y + 22, Ui.BLUE, 1.6f);
        Ui.centered(g, "Зон: " + Ui.countOwned(Team.RED) + "   |   Зон: " + Ui.countOwned(Team.BLUE), x + pw / 2, y + 40, Ui.DIM);

        for (int i = 0; i < n; i++) {
            ZoneInfo z = zones().get(i);
            int ry = y + 54 + i * 12;
            g.fill(x + 8, ry + 1, x + 16, ry + 9, Ui.zoneColor(z));
            Ui.text(g, z.name(), x + 22, ry + 1, Ui.WHITE);
            Ui.rightAligned(g, Math.abs(z.control()) + "%", x + pw - 8, ry + 1, Ui.DIM);
        }
        Ui.centered(g, "Вы: " + Ui.teamName(ClientState.myTeam), x + pw / 2, y + ph - 12, Ui.teamColor(ClientState.myTeam));
    }

    private static void s10(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String dim = mc.level.dimension().location().toString();

        int size = 96, x = w - size - 8, y = Ui.rightTop();
        Ui.panel(g, x, y, size, size);

        double minX = mc.player.getX(), maxX = minX, minZ = mc.player.getZ(), maxZ = minZ;
        for (ZoneInfo z : zones()) {
            if (!z.dimension().equals(dim)) continue;
            minX = Math.min(minX, z.minX()); maxX = Math.max(maxX, z.maxX());
            minZ = Math.min(minZ, z.minZ()); maxZ = Math.max(maxZ, z.maxZ());
        }
        double inner = size - 8;
        double scale = Math.min(inner / Math.max(1, maxX - minX), inner / Math.max(1, maxZ - minZ));
        double offX = x + 4 + (inner - (maxX - minX) * scale) / 2;
        double offZ = y + 4 + (inner - (maxZ - minZ) * scale) / 2;

        for (ZoneInfo z : zones()) {
            if (!z.dimension().equals(dim)) continue;
            int x1 = (int) (offX + (z.minX() - minX) * scale), x2 = (int) (offX + (z.maxX() - minX) * scale);
            int y1 = (int) (offZ + (z.minZ() - minZ) * scale), y2 = (int) (offZ + (z.maxZ() - minZ) * scale);
            g.fill(x1, y1, x2, y2, Ui.alpha(Ui.zoneColor(z), 0xA0));
            g.renderOutline(x1, y1, x2 - x1, y2 - y1, 0xAA000000);
            Ui.centered(g, Ui.letter(z), (x1 + x2) / 2, (y1 + y2) / 2 - 4, Ui.WHITE);
        }
        int px = (int) (offX + (mc.player.getX() - minX) * scale);
        int pz = (int) (offZ + (mc.player.getZ() - minZ) * scale);
        g.fill(px - 3, pz, px + 4, pz + 1, Ui.WHITE);
        g.fill(px, pz - 3, px + 1, pz + 4, Ui.WHITE);

        Ui.centered(g, red() + " : " + blue() + "  " + Ui.time(ClientState.elapsedSeconds), x + size / 2, y + size + 4, Ui.WHITE);
    }
}
