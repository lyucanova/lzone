/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.hud;

import com.lyucaNova.lzone.client.ClientState;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;

public final class Ui {
    public static int RED = 0xFFE5484D;
    public static int BLUE = 0xFF3E9BFF;
    public static final int NEUTRAL = 0xFF8A8F98;
    public static final int WARN = 0xFFFFC53D;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int DIM = 0xFFB0B6BF;
    public static final int PANEL = 0xB0101418;

    private Ui() {}

    public static Font font() { return Minecraft.getInstance().font; }

    public static String tr(String key, Object... args) {
        return net.minecraft.client.resources.language.I18n.get(key, args);
    }

    public static int teamColor(Team t) {
        return t == Team.RED ? RED : t == Team.BLUE ? BLUE : NEUTRAL;
    }

    public static int mix(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int color, int a) { return (a << 24) | (color & 0xFFFFFF); }

    public static int zoneColor(ZoneInfo z) {
        if (z.contested() && (System.currentTimeMillis() / 300) % 2 == 0) return WARN;
        if (z.owner() != Team.NONE) return teamColor(z.owner());
        float k = Math.abs(z.control()) / 100f;
        return mix(NEUTRAL, z.control() > 0 ? RED : BLUE, k);
    }

    public static void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void roundedOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + 1, color);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        rounded(g, x, y, w, h, PANEL);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + 10, 0x22FFFFFF, 0x00FFFFFF);
        roundedOutline(g, x, y, w, h, 0x38FFFFFF);
    }

    public static int rightReserved() {
        return com.lyucaNova.lzone.client.ClientSettings.minimap ? 8 + com.lyucaNova.lzone.client.MiniMap.SIZE + 8 : 8;
    }

    public static int rightTop() { return rightReserved(); }

    private static final java.util.Map<String, double[]> ANIM = new java.util.HashMap<>();

    public static float smooth(String key, float target) {
        double now = System.nanoTime() / 1e9;
        double[] s = ANIM.get(key);
        if (s == null) { ANIM.put(key, new double[]{target, now}); return target; }
        double dt = Math.min(0.25, now - s[1]);
        s[1] = now;
        s[0] += (target - s[0]) * Math.min(1.0, dt * 9.0);
        return (float) s[0];
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color) {
        float f = smooth("bar" + x + "," + y + "," + w, Math.max(0f, Math.min(1f, fraction)));
        rounded(g, x, y, w, h, 0xFF1A1F25);
        int fw = Math.round(w * f);
        if (fw > 1) {
            rounded(g, x, y, fw, h, color);
            g.fillGradient(x + 1, y, x + Math.max(1, fw - 1), y + Math.max(1, h / 2), 0x55FFFFFF, 0x00FFFFFF);
        }
    }

    public static void centerBar(GuiGraphics g, int x, int y, int w, int h, int control) {
        float c = smooth("cb" + x + "," + y + "," + w, control);
        rounded(g, x, y, w, h, 0xFF1A1F25);
        int mid = x + w / 2;
        int len = Math.round(w / 2f * Math.abs(c) / 100f);
        if (len > 0) {
            int col = c > 0 ? RED : BLUE;
            if (c > 0) g.fill(mid - len, y, mid, y + h, col); else g.fill(mid, y, mid + len, y + h, col);
            int x1 = c > 0 ? mid - len : mid, x2 = c > 0 ? mid : mid + len;
            g.fillGradient(x1, y, x2, y + Math.max(1, h / 2), 0x55FFFFFF, 0x00FFFFFF);
        }
        g.fill(mid, y - 1, mid + 1, y + h + 1, WHITE);
    }

    public static void chip(GuiGraphics g, int x, int y, int size, ZoneInfo z) {
        g.fill(x, y, x + size, y + size, zoneColor(z));
        g.renderOutline(x, y, size, size, 0xAA000000);
        String l = letter(z);
        float scale = size >= 20 ? 1.3f : 1f;
        int tw = widthScaled(l, scale);
        textScaled(g, l, x + (size - tw) / 2, y + (size - Math.round(8 * scale)) / 2 + 1, WHITE, scale);
    }

    public static String letter(ZoneInfo z) {
        return z.name().isEmpty() ? "?" : z.name().substring(0, 1).toUpperCase();
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font(), s, x, y, color, true);
    }

    public static void centered(GuiGraphics g, String s, int cx, int y, int color) {
        g.drawString(font(), s, cx - font().width(s) / 2, y, color, true);
    }

    public static void rightAligned(GuiGraphics g, String s, int rx, int y, int color) {
        g.drawString(font(), s, rx - font().width(s), y, color, true);
    }

    public static int widthScaled(String s, float scale) { return Math.round(font().width(s) * scale); }

    public static void textScaled(GuiGraphics g, String s, int x, int y, int color, float scale) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.scale(scale, scale, 1f);
        g.drawString(font(), s, 0, 0, color, true);
        ps.popPose();
    }

    public static void arrow(GuiGraphics g, double cx, double cy, float yawDeg, float size, int fill) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.vertex.BufferBuilder bb = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        bb.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        org.joml.Matrix4f m = g.pose().last().pose();
        dart(bb, m, cx, cy, yawDeg, size + 1.6f, 0xF0000000);
        dart(bb, m, cx, cy, yawDeg, size, fill);
        com.mojang.blaze3d.vertex.Tesselator.getInstance().end();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
    }

    private static void dart(com.mojang.blaze3d.vertex.BufferBuilder bb, org.joml.Matrix4f m, double cx, double cy,
                             float yawDeg, float size, int argb) {
        double rad = Math.toRadians(yawDeg);
        double dx = -Math.sin(rad), dy = Math.cos(rad);
        double px = -dy, py = dx;
        double[][] v = {
                {cx + dx * size, cy + dy * size},
                {cx - dx * size * 0.75 + px * size * 0.7, cy - dy * size * 0.75 + py * size * 0.7},
                {cx - dx * size * 0.2, cy - dy * size * 0.2},
                {cx - dx * size * 0.75 - px * size * 0.7, cy - dy * size * 0.75 - py * size * 0.7}
        };
        int a = argb >>> 24 & 255, r = argb >> 16 & 255, gr = argb >> 8 & 255, b = argb & 255;
        for (double[] p : v) bb.vertex(m, (float) p[0], (float) p[1], 0).color(r, gr, b, a).endVertex();
    }

    public static String fit(String s, int maxW) {
        Font f = font();
        if (f.width(s) <= maxW) return s;
        String cut = s;
        while (cut.length() > 1 && f.width(cut + "…") > maxW) cut = cut.substring(0, cut.length() - 1);
        return cut + "…";
    }

    public static int wrapped(GuiGraphics g, String s, int x, int y, int maxW, int color) {
        var lines = font().split(net.minecraft.network.chat.Component.literal(s), maxW);
        int cy = y;
        for (var line : lines) {
            g.drawString(font(), line, x, cy, color, true);
            cy += 10;
        }
        return cy - y;
    }

    public static String time(int seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    public static ZoneInfo currentZone() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        String dim = mc.level.dimension().location().toString();
        Vec3 p = mc.player.position();
        for (ZoneInfo z : ClientState.zones) {
            if (!z.dimension().equals(dim)) continue;
            if (p.x >= z.minX() && p.x < z.maxX() && p.y >= z.minY() && p.y < z.maxY()
                    && p.z >= z.minZ() && p.z < z.maxZ()) return z;
        }
        return null;
    }

    public static int countOwned(Team team) {
        int n = 0;
        for (ZoneInfo z : ClientState.zones) if (z.owner() == team) n++;
        return n;
    }

    public static String teamName(Team t) {
        com.lyucaNova.lzone.country.Country c = countryOf(t);
        return c == null ? "—" : c.name().toUpperCase();
    }

    public static com.lyucaNova.lzone.country.Country countryOf(Team t) {
        String id = t == Team.RED ? ClientState.redCountry : t == Team.BLUE ? ClientState.blueCountry : "";
        return com.lyucaNova.lzone.country.Countries.get(id);
    }

    public static void flag(GuiGraphics g, String countryId, int x, int y, int w) {
        int h = w * 2 / 3;
        g.blit(flagTexture(countryId), x, y, w, h, 0, 0, 120, 80, 120, 80);
        g.renderOutline(x, y, w, h, 0xAA000000);
    }

    public static net.minecraft.resources.ResourceLocation flagTexture(String countryId) {
        return new net.minecraft.resources.ResourceLocation("lzone", "textures/flag/" + countryId + ".png");
    }
}
