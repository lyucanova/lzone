/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.item.WandItem;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class WandTargeting {
    public record Hit(String zone, int face, double distance) {}

    public static final String SELECTION = "@selection";

    public static final String[] FACE_KEYS = {"lzone.face.west", "lzone.face.east", "lzone.face.bottom",
            "lzone.face.top", "lzone.face.north", "lzone.face.south"};
    private static final double MAX_DIST = 64;

    private WandTargeting() {}

    public static double[] selectionBounds(Minecraft mc) {
        if (mc.player == null) return null;
        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof WandItem)) return null;
        int[] c = WandItem.cornersOf(stack);
        if (c == null) return null;
        return new double[]{Math.min(c[0], c[3]), Math.min(c[1], c[4]), Math.min(c[2], c[5]),
                Math.max(c[0], c[3]) + 1, Math.max(c[1], c[4]) + 1, Math.max(c[2], c[5]) + 1};
    }

    public static Hit pick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        String dim = mc.level.dimension().location().toString();
        Vec3 o = mc.player.getEyePosition();
        Vec3 d = mc.player.getViewVector(1.0F);

        Hit best = null;
        for (ZoneInfo z : ClientState.zones) {
            if (!z.dimension().equals(dim)) continue;
            Hit h = intersect(o, d, z.name(), new double[]{z.minX(), z.minY(), z.minZ()}, new double[]{z.maxX(), z.maxY(), z.maxZ()});
            if (h != null && (best == null || h.distance() < best.distance())) best = h;
        }
        double[] sel = selectionBounds(mc);
        if (sel != null) {
            Hit h = intersect(o, d, SELECTION, new double[]{sel[0], sel[1], sel[2]}, new double[]{sel[3], sel[4], sel[5]});
            if (h != null && (best == null || h.distance() < best.distance())) best = h;
        }
        return best;
    }

    private static Hit intersect(Vec3 o, Vec3 d, String name, double[] mn, double[] mx) {
        double[] od = {o.x, o.y, o.z}, dd = {d.x, d.y, d.z};
        double tMin = Double.NEGATIVE_INFINITY, tMax = Double.POSITIVE_INFINITY;
        int faceMin = -1, faceMax = -1;

        for (int a = 0; a < 3; a++) {
            if (Math.abs(dd[a]) < 1e-9) {
                if (od[a] < mn[a] || od[a] > mx[a]) return null;
                continue;
            }
            double t1 = (mn[a] - od[a]) / dd[a], t2 = (mx[a] - od[a]) / dd[a];
            int f1 = a * 2, f2 = a * 2 + 1;
            if (t1 > t2) { double t = t1; t1 = t2; t2 = t; int f = f1; f1 = f2; f2 = f; }
            if (t1 > tMin) { tMin = t1; faceMin = f1; }
            if (t2 < tMax) { tMax = t2; faceMax = f2; }
            if (tMin > tMax) return null;
        }
        if (tMax < 0) return null;
        boolean inside = tMin < 0;
        double t = inside ? tMax : tMin;
        int face = inside ? faceMax : faceMin;
        if (face < 0 || t > MAX_DIST) return null;
        return new Hit(name, face, t);
    }
}
