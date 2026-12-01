/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import net.minecraft.client.gui.GuiGraphics;

public final class HudScale {
    private static final float BASE = 0.8f;
    private static final float MIN = 0.5f, MAX = 1.0f;

    private static float current = 1f;

    private HudScale() {}

    public interface Renderer { void render(GuiGraphics g, int w, int h); }

    public static float get(int w, int h) {
        float s = BASE * Math.min(h / 540f, w / 960f);
        return Math.max(MIN, Math.min(MAX, s));
    }

    public static float current() { return current; }

    public static void run(GuiGraphics g, int w, int h, Renderer renderer) {
        float s = get(w, h);
        current = s;
        g.pose().pushPose();
        g.pose().scale(s, s, 1f);
        renderer.render(g, Math.round(w / s), Math.round(h / s));
        g.pose().popPose();
        current = 1f;
    }

    public static void scissor(GuiGraphics g, int x1, int y1, int x2, int y2) {
        float s = current;
        g.enableScissor(Math.round(x1 * s), Math.round(y1 * s), Math.round(x2 * s), Math.round(y2 * s));
    }
}
