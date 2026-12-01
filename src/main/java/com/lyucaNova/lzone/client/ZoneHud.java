/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.country.Country;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import net.minecraft.client.gui.GuiGraphics;

public final class ZoneHud {
    private static final int W = 168, H = 50, MARGIN = 8;

    private ZoneHud() {}

    public static void render(GuiGraphics g, int w, int h) {
        if (ClientSettings.hudStyle == 0) return;
        ZoneInfo z = Ui.currentZone();
        if (z == null) return;

        int x = MARGIN, y = h - H - 56;
        int c = Ui.zoneColor(z);

        Ui.rounded(g, x, y, W, H, Ui.alpha(0xFF0D1116, 0xDC));
        g.fillGradient(x + 1, y + 1, x + W - 1, y + H - 1, Ui.alpha(c, 0x3C), Ui.alpha(c, 0));
        g.fill(x + 1, y + 1, x + 4, y + H - 1, c);
        Ui.roundedOutline(g, x, y, W, H, Ui.alpha(c, 0x90));

        Ui.text(g, Ui.tr("lzone.zonehud.you_are_in").toUpperCase(), x + 10, y + 6, Ui.DIM);
        Ui.textScaled(g, Ui.tr("lzone.zonehud.zone", z.name()), x + 10, y + 16, Ui.WHITE, 1.4f);

        Country owner = z.owner() == Team.NONE ? null : Ui.countryOf(z.owner());
        if (owner != null) Ui.flag(g, owner.id(), x + W - 36, y + 8, 28);

        Ui.centerBar(g, x + 10, y + 34, W - 20, 5, z.control());

        String state;
        if (z.contested()) state = Ui.tr("lzone.zonehud.contested");
        else if (z.owner() != Team.NONE) state = Ui.tr("lzone.zonehud.held", Ui.teamName(z.owner()));
        else if (z.control() == 0) state = Ui.tr("lzone.zonehud.neutral");
        else state = Ui.tr("lzone.zonehud.capturing", Ui.teamName(z.control() > 0 ? Team.RED : Team.BLUE), Math.abs(z.control()));
        Ui.text(g, state, x + 10, y + 41, c);
    }
}
