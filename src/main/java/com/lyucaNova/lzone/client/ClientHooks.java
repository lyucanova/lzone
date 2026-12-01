/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.screen.AdminScreen;
import net.minecraft.client.Minecraft;

public final class ClientHooks {
    private ClientHooks() {}

    public static void openWandName(int[] corners, boolean placeFlagByDefault) {
        Minecraft.getInstance().setScreen(new com.lyucaNova.lzone.client.screen.WandNameScreen(corners, placeFlagByDefault));
    }

    public static void openAdminScreen() {
        Minecraft.getInstance().setScreen(new AdminScreen());
    }
}
