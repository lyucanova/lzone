/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.item.WandItem;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;

public final class WandRenderer {
    private WandRenderer() {}

    public static void render(PoseStack pose, MultiBufferSource.BufferSource buffers, Minecraft mc) {
        if (mc.player == null) return;
        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof WandItem)) return;

        int mode = WandItem.getMode(stack);
        int[] box = WandItem.cornersOf(stack);
        if (box != null) {
            drawBlockBox(pose, buffers, box, 0.24f, 0.84f, 0.84f, 0.16f);
        } else if (mode == WandItem.MODE_CORNERS) {
            for (String key : new String[]{"p1", "p2"}) {
                int[] p = WandItem.getPoint(stack, key);
                if (p != null) drawBlockBox(pose, buffers, new int[]{p[0], p[1], p[2], p[0], p[1], p[2]}, 0.24f, 0.84f, 0.84f, 0.3f);
            }
        }
        if (mode == WandItem.MODE_CENTER) {
            int[] c = WandItem.getPoint(stack, "c");
            if (c != null) drawBlockBox(pose, buffers, new int[]{c[0], c[1], c[2], c[0], c[1], c[2]}, 1f, 0.8f, 0.2f, 0.35f);
        }

        WandTargeting.Hit hit = WandTargeting.pick(mc);
        if (hit != null) {
            double[] mn = null, mx = null;
            if (hit.zone().equals(WandTargeting.SELECTION)) {
                double[] sel = WandTargeting.selectionBounds(mc);
                if (sel != null) { mn = new double[]{sel[0], sel[1], sel[2]}; mx = new double[]{sel[3], sel[4], sel[5]}; }
            } else {
                for (ZoneInfo z : ClientState.zones) {
                    if (!z.name().equals(hit.zone())) continue;
                    mn = new double[]{z.minX(), z.minY(), z.minZ()};
                    mx = new double[]{z.maxX(), z.maxY(), z.maxZ()};
                }
            }
            if (mn != null) {
                int axis = hit.face() / 2;
                double plane = hit.face() % 2 == 1 ? mx[axis] : mn[axis];
                double[] a = mn.clone(), b = mx.clone();
                a[axis] = plane - 0.07;
                b[axis] = plane + 0.07;
                LevelRenderer.addChainedFilledBoxVertices(pose, buffers.getBuffer(RenderType.debugFilledBox()), a[0], a[1], a[2], b[0], b[1], b[2], 1f, 0.85f, 0.2f, 0.45f);
                LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), a[0], a[1], a[2], b[0], b[1], b[2], 1f, 0.9f, 0.3f, 1f);
            }
        }
    }

    private static void drawBlockBox(PoseStack pose, MultiBufferSource.BufferSource buffers, int[] box,
                                     float r, float g, float b, float alpha) {
        double x1 = Math.min(box[0], box[3]), y1 = Math.min(box[1], box[4]), z1 = Math.min(box[2], box[5]);
        double x2 = Math.max(box[0], box[3]) + 1, y2 = Math.max(box[1], box[4]) + 1, z2 = Math.max(box[2], box[5]) + 1;
        LevelRenderer.addChainedFilledBoxVertices(pose, buffers.getBuffer(RenderType.debugFilledBox()), x1, y1, z1, x2, y2, z2, r, g, b, alpha);
        LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), x1, y1, z1, x2, y2, z2, r, g, b, 1f);
    }
}
