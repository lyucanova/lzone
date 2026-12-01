/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.team;

public enum Team {
    NONE,
    RED,
    BLUE;

    public static Team fromId(int id) {
        Team[] all = values();
        return (id >= 0 && id < all.length) ? all[id] : NONE;
    }
}
