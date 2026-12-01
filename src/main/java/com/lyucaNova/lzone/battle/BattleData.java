/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.battle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

public class BattleData extends SavedData {
    public static final String NAME = "lzone_battle";

    public static BattleData load(CompoundTag tag) {
        Battle.loadNbt(tag);
        return new BattleData();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        Battle.saveNbt(tag);
        return tag;
    }
}
