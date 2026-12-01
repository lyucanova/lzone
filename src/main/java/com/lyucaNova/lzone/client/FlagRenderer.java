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
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FlagRenderer {
    private static final double POLE_MAX = 8.0;
    private static final double FLAG_W = 2.7, FLAG_H = 1.8;

    private FlagRenderer() {}

    public static void render(PoseStack pose, Vec3 cam, MultiBufferSource.BufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        String dim = mc.level.dimension().location().toString();

        for (ZoneInfo z : ClientState.zones) {
            if (!z.dimension().equals(dim)) continue;
            double cx = (z.minX() + z.maxX()) / 2, cz = (z.minZ() + z.maxZ()) / 2;
            double base = z.minY();
            double pole = Math.max(4.0, Math.min(POLE_MAX, z.maxY() - z.minY() - 0.5));

            double dx = cam.x - cx, dz = cam.z - cz;
            double dist = Math.sqrt(dx * dx + dz * dz + (cam.y - base) * (cam.y - base));
            if (dist > 200) continue;

            drawLabel(pose, buffers, mc, z, cx, base + pole + 1.0, cz, dist);
        }
    }

    private static void drawLabel(PoseStack pose, MultiBufferSource.BufferSource buffers, Minecraft mc,
                                  ZoneInfo z, double x, double y, double zPos, double dist) {
        Font font = mc.font;
        String owner = z.owner() == Team.NONE ? "нейтральная" : Ui.teamName(z.owner());
        String text = "Зона " + z.name() + " · " + owner + " · " + Math.abs(z.control()) + "%"
                + (z.contested() ? " · БОЙ" : "");

        float scale = 0.025f * (float) Math.max(1.0, Math.min(dist / 14.0, 8.0));
        pose.pushPose();
        pose.translate(x, y, zPos);
        pose.mulPose(mc.gameRenderer.getMainCamera().rotation());
        pose.scale(-scale, -scale, scale);
        font.drawInBatch(text, -font.width(text) / 2f, 0, Ui.zoneColor(z), false, pose.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0x66000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
        buffers.endBatch();
    }
}
