/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.screen;

import com.lyucaNova.lzone.client.ClientEvents;
import com.lyucaNova.lzone.client.ClientState;
import com.lyucaNova.lzone.client.TerrainCache;
import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.network.AlliesPacket.Ally;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MapScreen extends Screen {
    private static final int PANEL_W = 236;
    private static final int ROW = 28;

    private double centerX, centerZ;
    private double zoom = 1.0;
    private String selected = null;
    private boolean draggingMap;

    public MapScreen() {
        super(Component.translatable("lzone.map.title"));
    }

    private int mapX0() { return 10; }
    private int mapY0() { return 10; }
    private int mapX1() { return width - PANEL_W - 20; }
    private int mapY1() { return height - 10; }
    private int panelX() { return width - PANEL_W - 10; }

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) { centerX = mc.player.getX(); centerZ = mc.player.getZ(); }
        double minX = centerX, maxX = centerX, minZ = centerZ, maxZ = centerZ;
        for (ZoneInfo z : ClientState.zones) {
            minX = Math.min(minX, z.minX()); maxX = Math.max(maxX, z.maxX());
            minZ = Math.min(minZ, z.minZ()); maxZ = Math.max(maxZ, z.maxZ());
        }
        centerX = (minX + maxX) / 2; centerZ = (minZ + maxZ) / 2;
        double fit = Math.min((mapX1() - mapX0() - 60) / Math.max(20, maxX - minX),
                (mapY1() - mapY0() - 60) / Math.max(20, maxZ - minZ));
        zoom = Math.max(0.1, Math.min(4.0, fit));
        if (selected == null && !ClientState.zones.isEmpty()) selected = ClientState.zones.get(0).name();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private double sx(double wx) { return (mapX0() + mapX1()) / 2.0 + (wx - centerX) * zoom; }
    private double sy(double wz) { return (mapY0() + mapY1()) / 2.0 + (wz - centerZ) * zoom; }
    private double wx(double px) { return centerX + (px - (mapX0() + mapX1()) / 2.0) / zoom; }
    private double wz(double py) { return centerZ + (py - (mapY0() + mapY1()) / 2.0) / zoom; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        Minecraft mc = Minecraft.getInstance();
        String dim = mc.level == null ? "" : mc.level.dimension().location().toString();

        drawMap(g, mc, dim, mouseX, mouseY);
        drawPanel(g, dim);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawMap(GuiGraphics g, Minecraft mc, String dim, int mouseX, int mouseY) {
        int x0 = mapX0(), y0 = mapY0(), x1 = mapX1(), y1 = mapY1();
        g.fill(x0, y0, x1, y1, 0xFF0C1014);
        g.enableScissor(x0, y0, x1, y1);
        TerrainCache.beginFrame();
        TerrainCache.draw(g, centerX, centerZ, zoom, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0, y1 - y0);

        int[] steps = {8, 16, 32, 64, 128, 256, 512, 1024};
        int step = steps[steps.length - 1];
        for (int s : steps) if (s * zoom >= 56) { step = s; break; }
        double leftW = centerX - (x1 - x0) / 2.0 / zoom, rightW = centerX + (x1 - x0) / 2.0 / zoom;
        double topW = centerZ - (y1 - y0) / 2.0 / zoom, botW = centerZ + (y1 - y0) / 2.0 / zoom;
        for (double gx = Math.floor(leftW / step) * step; gx <= rightW; gx += step) {
            int px = (int) sx(gx);
            g.fill(px, y0, px + 1, y1, 0x26FFFFFF);
            Ui.text(g, String.valueOf((int) gx), px + 3, y0 + 3, 0x88FFFFFF);
        }
        for (double gz = Math.floor(topW / step) * step; gz <= botW; gz += step) {
            int py = (int) sy(gz);
            g.fill(x0, py, x1, py + 1, 0x26FFFFFF);
            Ui.text(g, String.valueOf((int) gz), x0 + 3, py + 3, 0x88FFFFFF);
        }

        for (ZoneInfo z : ClientState.zones) {
            if (!z.dimension().equals(dim)) continue;
            int zx1 = (int) sx(z.minX()), zx2 = (int) sx(z.maxX()), zy1 = (int) sy(z.minZ()), zy2 = (int) sy(z.maxZ());
            boolean sel = z.name().equals(selected);
            int col = Ui.zoneColor(z);
            g.fill(zx1, zy1, zx2, zy2, Ui.alpha(col, sel ? 0x78 : 0x4C));
            g.renderOutline(zx1, zy1, zx2 - zx1, zy2 - zy1, sel ? Ui.WHITE : Ui.alpha(col, 0xE0));
            int cx = (zx1 + zx2) / 2, cy = (zy1 + zy2) / 2;
            Ui.centered(g, z.name(), cx, cy - 10, Ui.WHITE);
            if (zx2 - zx1 > 64) {
                String owner = z.owner() == Team.NONE ? Ui.tr("lzone.zone.neutral") : Ui.teamName(z.owner());
                Ui.centered(g, owner + " " + Math.abs(z.control()) + "%", cx, cy + 2, Ui.WHITE);
            }
        }

        int teamColor = Ui.teamColor(ClientState.myTeam);
        String me = mc.player == null ? "" : mc.player.getGameProfile().getName();
        for (Ally a : ClientState.allies) {
            if (!a.dimension().equals(dim) || a.name().equals(me)) continue;
            double ax = sx(a.x()), ay = sy(a.z());
            Ui.arrow(g, ax, ay, a.yaw(), 5.5f, teamColor);
            if (zoom >= 0.35) Ui.text(g, a.name(), (int) ax + 8, (int) ay - 4, Ui.WHITE);
        }
        if (mc.player != null) {
            double px = sx(mc.player.getX()), py = sy(mc.player.getZ());
            Ui.arrow(g, px, py, mc.player.getYRot(), 7f, Ui.WHITE);
            Ui.text(g, Ui.tr("lzone.map.you"), (int) px + 10, (int) py - 4, Ui.WHITE);
        }
        g.disableScissor();
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, 0x66FFFFFF);

        Ui.text(g, Ui.tr("lzone.map.help"), x0 + 6, y1 - 12, Ui.DIM);
        if (mouseX >= x0 && mouseX <= x1 && mouseY >= y0 && mouseY <= y1) {
            String c = (int) Math.floor(wx(mouseX)) + ", " + (int) Math.floor(wz(mouseY));
            Ui.rightAligned(g, c, x1 - 6, y1 - 12, Ui.WHITE);
        }
    }

    private void drawPanel(GuiGraphics g, String dim) {
        int px = panelX(), py = 10, pw = PANEL_W;
        Ui.panel(g, px, py, pw, height - 20);

        Ui.flag(g, ClientState.redCountry, px + 10, py + 10, 36);
        Ui.flag(g, ClientState.blueCountry, px + pw - 46, py + 10, 36);
        Ui.centered(g, ClientState.redScore + " : " + ClientState.blueScore, px + pw / 2, py + 12, Ui.WHITE);
        Ui.centered(g, Ui.time(ClientState.elapsedSeconds), px + pw / 2, py + 26, Ui.DIM);

        int ry = py + 52;
        if (ClientState.zones.isEmpty()) Ui.centered(g, Ui.tr("lzone.map.no_zones"), px + pw / 2, ry + 10, Ui.DIM);
        for (ZoneInfo z : ClientState.zones) {
            if (ry + ROW > height - 14) break;
            boolean sel = z.name().equals(selected);
            if (sel) Ui.rounded(g, px + 4, ry - 2, pw - 8, ROW - 2, 0x40FFFFFF);
            Ui.chip(g, px + 10, ry + 1, 14, z);
            Ui.text(g, Ui.tr("lzone.zonehud.zone", z.name()), px + 30, ry + 3, Ui.WHITE);
            String owner = z.owner() == Team.NONE ? Ui.tr("lzone.zone.neutral") : Ui.teamName(z.owner());
            Ui.rightAligned(g, owner + " " + Math.abs(z.control()) + "%", px + pw - 10, ry + 3, Ui.zoneColor(z));
            Ui.centerBar(g, px + 30, ry + 16, pw - 42, 4, z.control());
            ry += ROW;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int px = panelX(), ry = 62;
        for (ZoneInfo z : ClientState.zones) {
            if (mx >= px + 4 && mx <= px + PANEL_W - 4 && my >= ry - 2 && my < ry + ROW - 2) {
                selected = z.name();
                centerOn(z);
                return true;
            }
            ry += ROW;
        }
        if (mx >= mapX0() && mx <= mapX1() && my >= mapY0() && my <= mapY1()) {
            for (ZoneInfo z : ClientState.zones) {
                if (mx >= sx(z.minX()) && mx <= sx(z.maxX()) && my >= sy(z.minZ()) && my <= sy(z.maxZ())) selected = z.name();
            }
            draggingMap = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private void centerOn(ZoneInfo z) {
        centerX = (z.minX() + z.maxX()) / 2;
        centerZ = (z.minZ() + z.maxZ()) / 2;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingMap) { centerX -= dx / zoom; centerZ -= dy / zoom; return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingMap = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx >= mapX0() && mx <= mapX1() && my >= mapY0() && my <= mapY1()) {
            double bx = wx(mx), bz = wz(my);
            zoom = Math.max(0.05, Math.min(8.0, zoom * (delta > 0 ? 1.15 : 1 / 1.15)));
            centerX += bx - wx(mx);
            centerZ += bz - wz(my);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientEvents.OPEN_MAP.matches(keyCode, scanCode)) { onClose(); return true; }
        if (keyCode == 32) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) { centerX = mc.player.getX(); centerZ = mc.player.getZ(); }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
