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
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Notifications {
    private record Notice(String label, String title, int color, String countryId, long start) {}

    private static final List<Notice> NOTICES = new ArrayList<>();
    private static final long LIFE_MS = 5500, FADE_IN = 380, FADE_OUT = 600;
    private static final int MAX_SHOWN = 3;

    private Notifications() {}

    public static void onSync(List<ZoneInfo> oldZones, List<ZoneInfo> newZones) {
        if (oldZones.isEmpty()) return;
        Map<String, Team> before = new HashMap<>();
        for (ZoneInfo z : oldZones) before.put(z.name(), z.owner());

        for (ZoneInfo z : newZones) {
            Team was = before.get(z.name());
            if (was == null || was == z.owner()) continue;
            if (z.owner() == Team.NONE) {
                push(Ui.tr("lzone.notice.neutralized", z.name()), Ui.tr("lzone.notice.neutral_sub"), Ui.NEUTRAL, "");
            } else {
                Country c = Ui.countryOf(z.owner());
                push(Ui.tr("lzone.notice.captured", z.name()), c == null ? "" : c.name(),
                        Ui.teamColor(z.owner()), c == null ? "" : c.id());
            }
        }
    }

    private static void push(String label, String title, int color, String countryId) {
        NOTICES.add(new Notice(label.toUpperCase(), title, color, countryId, System.currentTimeMillis()));
        while (NOTICES.size() > 6) NOTICES.remove(0);
        try {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_IN, 1.0F));
        } catch (Exception ignored) { }
    }

    public static void render(GuiGraphics g, int w, int h) {
        long now = System.currentTimeMillis();
        NOTICES.removeIf(n -> now - n.start() > LIFE_MS);

        int shown = 0;
        for (int i = NOTICES.size() - 1; i >= 0 && shown < MAX_SHOWN; i--, shown++) {
            Notice n = NOTICES.get(i);
            long age = now - n.start();

            float in = Math.min(1f, age / (float) FADE_IN);
            float out = Math.min(1f, (LIFE_MS - age) / (float) FADE_OUT);
            float alpha = Math.max(0f, Math.min(in, out));
            float ease = 1f - (float) Math.pow(1f - in, 3);
            int bw = 236, bh = 46;
            int x = 8 - Math.round((1f - ease) * (bw + 8));
            int y = 58 + shown * (bh + 6);

            int a = Math.round(alpha * 255);
            if (a < 6) continue;
            int c = n.color();

            Ui.rounded(g, x, y, bw, bh, Ui.alpha(0xFF0D1116, Math.round(alpha * 0xE0)));
            g.fillGradient(x + 1, y + 1, x + bw - 1, y + bh - 1, Ui.alpha(c, Math.round(alpha * 0x46)), Ui.alpha(c, 0));
            g.fill(x + 1, y + 1, x + 5, y + bh - 1, Ui.alpha(c, a));
            Ui.roundedOutline(g, x, y, bw, bh, Ui.alpha(c, Math.round(alpha * 150)));

            int tx = x + 14;
            if (!n.countryId().isEmpty()) {
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
                Ui.flag(g, n.countryId(), x + 12, y + 8, 42);
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                tx = x + 64;
            }
            Ui.textScaled(g, n.label(), tx, y + 8, Ui.alpha(c, a), 0.85f);
            if (!n.title().isEmpty()) Ui.textScaled(g, n.title(), tx, y + 21, Ui.alpha(Ui.WHITE, Math.max(a, 8)), 1.35f);

            float life = Math.max(0f, 1f - age / (float) LIFE_MS);
            g.fill(x + 6, y + bh - 4, x + 6 + Math.round((bw - 12) * life), y + bh - 2, Ui.alpha(c, Math.round(alpha * 190)));
        }
    }
}
