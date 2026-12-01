/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.Ui;
import net.minecraft.client.Minecraft;

public final class TabFx {
    private TabFx() {}

    public static float progress() {
        Minecraft mc = Minecraft.getInstance();
        boolean down = mc.player != null && mc.screen == null && mc.options.keyPlayerList.isDown();
        return Ui.smooth("tabfx", down ? 1f : 0f);
    }
}
