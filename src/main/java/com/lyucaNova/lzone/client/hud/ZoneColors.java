/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.hud;

import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;

public final class ZoneColors {
    private ZoneColors() {}

    public static int of(ZoneInfo zone) {
        return Ui.zoneColor(zone);
    }
}
