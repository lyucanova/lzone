/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.block.FlagBaseBlock;
import com.lyucaNova.lzone.block.FlagBlockEntity;
import com.lyucaNova.lzone.block.ModBlocks;
import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.country.Country;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.lyucaNova.lzone.team.Team;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

public class FlagBlockEntityRenderer implements BlockEntityRenderer<FlagBlockEntity> {
    private static final double FLAG_W = 2.7, FLAG_H = 1.8;
    private static final int SEGMENTS = 10;

    public FlagBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FlagBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockPos pos = be.getBlockPos();

        ZoneInfo zone = findZone(level.dimension().location().toString(), pos);
        if (zone == null) return;
        float ctrl = Ui.smooth("flag" + pos.asLong(), zone.control());
        if (Math.abs(ctrl) < 1f) return;

        Country country = Ui.countryOf(ctrl > 0 ? Team.RED : Team.BLUE);
        if (country == null) return;

        int h = 1;
        while (h < 20 && level.getBlockState(pos.above(h)).is(ModBlocks.FLAG_POLE.get())) h++;
        double travel = Math.max(0, h + 0.8 - FLAG_H - 0.4);
        double bottom = 0.4 + travel * (Math.abs(ctrl) / 100.0);
        double top = bottom + FLAG_H;

        Direction dir = be.getBlockState().getValue(FaceProperty.FACING);
        double dx = dir.getStepX(), dz = dir.getStepZ();
        double px = -dz, pz = dx;

        float time = (level.getGameTime() + partialTick) * 0.15f;
        var tex = Ui.flagTexture(country.id());
        VertexConsumer vc = buffers.getBuffer(RenderType.text(tex));
        Matrix4f m = pose.last().pose();

        for (int i = 0; i < SEGMENTS; i++) {
            double t0 = (double) i / SEGMENTS, t1 = (double) (i + 1) / SEGMENTS;
            double[] a = point(dx, dz, px, pz, t0, time);
            double[] b = point(dx, dz, px, pz, t1, time);
            float u0 = (float) t0, u1 = (float) t1;
            v(vc, m, a[0], top, a[1], u0, 0f, light);
            v(vc, m, a[0], bottom, a[1], u0, 1f, light);
            v(vc, m, b[0], bottom, b[1], u1, 1f, light);
            v(vc, m, b[0], top, b[1], u1, 0f, light);
            v(vc, m, b[0], top, b[1], u1, 0f, light);
            v(vc, m, b[0], bottom, b[1], u1, 1f, light);
            v(vc, m, a[0], bottom, a[1], u0, 1f, light);
            v(vc, m, a[0], top, a[1], u0, 0f, light);
        }
    }

    private static double[] point(double dx, double dz, double px, double pz, double t, float time) {
        double dist = 0.1 + FLAG_W * t;
        double wave = 0.14 * t * Math.sin(time - t * 5.0);
        return new double[]{0.5 + dx * dist + px * wave, 0.5 + dz * dist + pz * wave};
    }

    private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, float u, float vv, int light) {
        vc.vertex(m, (float) x, (float) y, (float) z).color(255, 255, 255, 255).uv(u, vv).uv2(light).endVertex();
    }

    private static ZoneInfo findZone(String dim, BlockPos pos) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        for (ZoneInfo zi : ClientState.zones) {
            if (zi.dimension().equals(dim) && x >= zi.minX() && x < zi.maxX()
                    && y >= zi.minY() && y < zi.maxY() && z >= zi.minZ() && z < zi.maxZ()) return zi;
        }
        return null;
    }

    @Override
    public int getViewDistance() { return 128; }

    @Override
    public boolean shouldRenderOffScreen(FlagBlockEntity be) { return true; }

    private static final class FaceProperty {
        static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = FlagBaseBlock.FACING;
    }
}
