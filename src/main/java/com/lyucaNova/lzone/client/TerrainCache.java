/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TerrainCache {
    private static final class Tile {
        ResourceLocation id;
        DynamicTexture tex;
        long updated;
    }

    private static final Map<Long, Tile> TILES = new HashMap<>();
    private static final long REFRESH_MS = 2500;
    private static final int MAX_TILES = 3000;
    private static ClientLevel cachedLevel;
    private static int budget;

    private TerrainCache() {}

    public static void beginFrame() {
        budget = 6;
        ClientLevel level = Minecraft.getInstance().level;
        if (level != cachedLevel || TILES.size() > MAX_TILES) {
            clear();
            cachedLevel = level;
        }
    }

    private static void clear() {
        Minecraft mc = Minecraft.getInstance();
        for (Tile t : TILES.values()) mc.getTextureManager().release(t.id);
        TILES.clear();
    }

    private static ResourceLocation tile(ClientLevel level, int cx, int cz) {
        long key = (long) cx & 0xFFFFFFFFL | ((long) cz & 0xFFFFFFFFL) << 32;
        Tile t = TILES.get(key);
        long now = System.currentTimeMillis();

        if (t == null) {
            if (budget <= 0 || !level.hasChunk(cx, cz)) return null;
            t = new Tile();
            t.id = new ResourceLocation("lzone", "terrain/c" + cx + "_" + cz);
            t.tex = new DynamicTexture(16, 16, false);
            Minecraft.getInstance().getTextureManager().register(t.id, t.tex);
            t.tex.setFilter(false, false);
            TILES.put(key, t);
            compute(level, cx, cz, t, now);
            budget--;
        } else if (now - t.updated > REFRESH_MS && budget > 0 && level.hasChunk(cx, cz)) {
            compute(level, cx, cz, t, now);
            budget--;
        }
        return t.id;
    }

    private static void compute(ClientLevel level, int cx, int cz, Tile t, long now) {
        NativeImage img = t.tex.getPixels();
        if (img == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dz = 0; dz < 16; dz++) {
            for (int dx = 0; dx < 16; dx++) {
                img.setPixelRGBA(dx, dz, colorAt(level, pos, cx * 16 + dx, cz * 16 + dz));
            }
        }
        t.tex.upload();
        t.updated = now;
    }

    private static int colorAt(ClientLevel level, BlockPos.MutableBlockPos pos, int wx, int wz) {
        return colorAt(level, pos, wx, wz, null);
    }

    private static int colorAt(ClientLevel level, BlockPos.MutableBlockPos pos, int wx, int wz, int[] yOut) {
        int minY = level.getMinBuildHeight();
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;

        int y = top;
        BlockState state = null;
        MapColor color = MapColor.NONE;
        for (int i = 0; i < 40 && y >= minY; i++, y--) {
            pos.set(wx, y, wz);
            state = level.getBlockState(pos);
            color = state.getMapColor(level, pos);
            if (color != MapColor.NONE) break;
        }
        if (yOut != null) yOut[0] = Math.max(y, minY);
        if (color == MapColor.NONE || state == null) return 0xFF14181C;

        MapColor.Brightness b;
        if (state.getFluidState().is(FluidTags.WATER)) {
            int depth = 0, yy = y;
            while (yy > minY && depth < 14) {
                pos.set(wx, yy, wz);
                if (!level.getBlockState(pos).getFluidState().is(FluidTags.WATER)) break;
                yy--;
                depth++;
            }
            color = MapColor.WATER;
            b = depth <= 2 ? MapColor.Brightness.HIGH : depth <= 5 ? MapColor.Brightness.NORMAL
                    : depth <= 9 ? MapColor.Brightness.LOW : MapColor.Brightness.LOWEST;
        } else {
            int northTop = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz - 1) - 1;
            int diff = y - northTop;
            b = diff > 0 ? MapColor.Brightness.HIGH : diff == 0 ? MapColor.Brightness.NORMAL
                    : diff >= -3 ? MapColor.Brightness.LOW : MapColor.Brightness.LOWEST;
        }
        return color.calculateRGBColor(b);
    }

    public static void draw(GuiGraphics g, double centerX, double centerZ, double scale,
                            int screenCx, int screenCy, int viewW, int viewH) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        double halfW = viewW / 2.0 / scale + 16, halfH = viewH / 2.0 / scale + 16;
        int minCx = (int) Math.floor((centerX - halfW) / 16), maxCx = (int) Math.floor((centerX + halfW) / 16);
        int minCz = (int) Math.floor((centerZ - halfH) / 16), maxCz = (int) Math.floor((centerZ + halfH) / 16);
        if ((long) (maxCx - minCx + 1) * (maxCz - minCz + 1) > 4000) return;

        int ccx = (int) Math.floor(centerX / 16), ccz = (int) Math.floor(centerZ / 16);
        List<int[]> order = new ArrayList<>();
        for (int cz = minCz; cz <= maxCz; cz++) for (int cx = minCx; cx <= maxCx; cx++) order.add(new int[]{cx, cz});
        order.sort((a, b) -> Integer.compare((a[0] - ccx) * (a[0] - ccx) + (a[1] - ccz) * (a[1] - ccz),
                (b[0] - ccx) * (b[0] - ccx) + (b[1] - ccz) * (b[1] - ccz)));

        for (int[] c : order) {
            ResourceLocation id = tile(level, c[0], c[1]);
            if (id == null) continue;
            int x1 = (int) Math.round(screenCx + (c[0] * 16 - centerX) * scale);
            int x2 = (int) Math.round(screenCx + ((c[0] + 1) * 16 - centerX) * scale);
            int y1 = (int) Math.round(screenCy + (c[1] * 16 - centerZ) * scale);
            int y2 = (int) Math.round(screenCy + ((c[1] + 1) * 16 - centerZ) * scale);
            if (x2 <= x1 || y2 <= y1) continue;
            g.blit(id, x1, y1, x2 - x1, y2 - y1, 0, 0, 16, 16, 16, 16);
        }
    }
}
