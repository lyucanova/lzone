/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.network.AlliesPacket.Ally;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class MiniMap {
    public static final int SIZE = 100;
    private static final double RANGE = 64;

    private MiniMap() {}

    public static void render(GuiGraphics g, int w, int h) {
        if (!ClientSettings.minimap || ClientState.zones.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        int x = w - SIZE - 8, y = 8;
        double scale = SIZE / (2 * RANGE);
        double cx = x + SIZE / 2.0, cy = y + SIZE / 2.0;
        String dim = mc.level.dimension().location().toString();

        g.fill(x, y, x + SIZE, y + SIZE, 0xFF0C1014);
        HudScale.scissor(g, x, y, x + SIZE, y + SIZE);
        TerrainCache.beginFrame();
        TerrainCache.draw(g, mc.player.getX(), mc.player.getZ(), scale, (int) cx, (int) cy, SIZE, SIZE);

        for (ZoneInfo z : ClientState.zones) {
            if (!z.dimension().equals(dim)) continue;
            int x1 = (int) (cx + (z.minX() - mc.player.getX()) * scale), x2 = (int) (cx + (z.maxX() - mc.player.getX()) * scale);
            int y1 = (int) (cy + (z.minZ() - mc.player.getZ()) * scale), y2 = (int) (cy + (z.maxZ() - mc.player.getZ()) * scale);
            g.fill(x1, y1, x2, y2, Ui.alpha(Ui.zoneColor(z), 0x80));
            g.renderOutline(x1, y1, x2 - x1, y2 - y1, 0xAA000000);
            Ui.centered(g, Ui.letter(z), (x1 + x2) / 2, (y1 + y2) / 2 - 4, Ui.WHITE);
        }

        int teamColor = Ui.teamColor(ClientState.myTeam);
        for (Ally a : ClientState.allies) {
            if (!a.dimension().equals(dim) || a.name().equals(mc.player.getGameProfile().getName())) continue;
            double ax = cx + (a.x() - mc.player.getX()) * scale, ay = cy + (a.z() - mc.player.getZ()) * scale;
            Ui.arrow(g, ax, ay, a.yaw(), 3.6f, teamColor);
        }
        Ui.arrow(g, cx, cy, mc.player.getYRot(), 4.6f, Ui.WHITE);

        g.disableScissor();
        g.renderOutline(x, y, SIZE, SIZE, 0x66FFFFFF);
        Ui.text(g, "N", x + SIZE / 2 - 2, y + 2, Ui.DIM);
    }
}
