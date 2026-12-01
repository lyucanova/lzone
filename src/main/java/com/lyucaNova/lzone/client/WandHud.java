/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.item.WandItem;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WandHud {
    private static final int PAD = 8, LINE = 11, MARGIN = 8;

    private WandHud() {}

    private record Line(String text, int color) {}

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof WandItem)) return;

        int mode = WandItem.getMode(stack);
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(Ui.tr("lzone.wand.title", Ui.tr(mode == WandItem.MODE_CORNERS ? "lzone.wand.mode_corners" : "lzone.wand.mode_center")), Ui.WARN));

        int[] box = WandItem.cornersOf(stack);
        if (box != null) {
            int sx = Math.abs(box[3] - box[0]) + 1, sy = Math.abs(box[4] - box[1]) + 1, sz = Math.abs(box[5] - box[2]) + 1;
            lines.add(new Line(Ui.tr("lzone.wand.selected", sx, sy, sz), Ui.WHITE));
            lines.add(new Line(Ui.tr("lzone.wand.create_hint"), Ui.DIM));
        } else {
            lines.add(new Line(Ui.tr(mode == WandItem.MODE_CORNERS ? "lzone.wand.corners_hint" : "lzone.wand.center_hint"), Ui.WHITE));
        }

        WandTargeting.Hit hit = WandTargeting.pick(mc);
        if (hit != null) {
            String face = Ui.tr(WandTargeting.FACE_KEYS[hit.face()]);
            if (hit.zone().equals(WandTargeting.SELECTION)) {
                lines.add(new Line(Ui.tr("lzone.wand.face_selection", face), Ui.WARN));
            } else {
                for (ZoneInfo z : ClientState.zones) {
                    if (!z.name().equals(hit.zone())) continue;
                    lines.add(new Line(Ui.tr("lzone.wand.face_zone", z.name(), face, (int) (z.maxX() - z.minX()),
                            (int) (z.maxY() - z.minY()), (int) (z.maxZ() - z.minZ())), Ui.zoneColor(z)));
                }
            }
            lines.add(new Line(Ui.tr("lzone.wand.resize_hint"), Ui.DIM));
        } else {
            lines.add(new Line(Ui.tr("lzone.wand.aim_hint"), Ui.DIM));
            lines.add(new Line(Ui.tr("lzone.wand.mode_hint"), Ui.DIM));
        }

        Font font = mc.font;
        int maxText = w - 2 * MARGIN - 2 * PAD;
        int textW = 0;
        for (Line l : lines) textW = Math.max(textW, font.width(l.text()));
        int pw = Math.min(textW, maxText) + 2 * PAD;
        int ph = lines.size() * LINE + 2 * PAD - 3;
        int x = (w - pw) / 2, y = h - 64 - ph;

        Ui.panel(g, x, y, pw, ph);
        HudScale.scissor(g, x + 2, y + 2, x + pw - 2, y + ph - 2);
        int ty = y + PAD;
        for (Line l : lines) {
            Ui.text(g, l.text(), x + PAD, ty, l.color());
            ty += LINE;
        }
        g.disableScissor();
    }
}
