/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.ZoneColors;
import com.lyucaNova.lzone.network.SyncPacket.ZoneInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class BorderRenderer {
    public static final String[] NAMES = {
            "Границы: выключены",
            "Границы 1: линии",
            "Границы 2: стеклянный куб",
            "Границы 3: столбы по углам",
            "Границы 4: пульсирующий куб"
    };

    private BorderRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean holdingWand = mc.player != null && mc.player.getMainHandItem().getItem() instanceof com.lyucaNova.lzone.item.WandItem;
        if (ClientState.zones.isEmpty() && !holdingWand) return;

        int style = ClientSettings.borderStyle;
        String dim = mc.level.dimension().location().toString();

        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + event.getPartialTick();

        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        FlagRenderer.render(pose, cam, buffers);

        for (ZoneInfo z : ClientState.zones) {
            if (style == 0) break;
            if (!z.dimension().equals(dim)) continue;

            int color = ZoneColors.of(z);
            float r = (color >> 16 & 255) / 255f, gr = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
            double x1 = z.minX(), y1 = z.minY(), z1 = z.minZ(), x2 = z.maxX(), y2 = z.maxY(), z2 = z.maxZ();

            switch (style) {
                case 2 -> {
                    VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
                    LevelRenderer.addChainedFilledBoxVertices(pose, fill, x1, y1, z1, x2, y2, z2, r, gr, b, 0.18f);
                }
                case 3 -> {
                    VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
                    double t = 0.4;
                    pillar(pose, fill, x1, y1, z1, x1 + t, y2, z1 + t, r, gr, b);
                    pillar(pose, fill, x2 - t, y1, z1, x2, y2, z1 + t, r, gr, b);
                    pillar(pose, fill, x1, y1, z2 - t, x1 + t, y2, z2, r, gr, b);
                    pillar(pose, fill, x2 - t, y1, z2 - t, x2, y2, z2, r, gr, b);
                }
                case 4 -> {
                    float a = 0.08f + 0.12f * (float) (0.5 + 0.5 * Math.sin(time * 0.15));
                    VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
                    LevelRenderer.addChainedFilledBoxVertices(pose, fill, x1, y1, z1, x2, y2, z2, r, gr, b, a);
                }
                default -> { }
            }

            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox(pose, lines, x1, y1, z1, x2, y2, z2, r, gr, b, 1f);
        }

        WandRenderer.render(pose, buffers, mc);

        pose.popPose();
        buffers.endBatch(RenderType.debugFilledBox());
        buffers.endBatch(RenderType.lines());
    }

    private static void pillar(PoseStack pose, VertexConsumer c, double x1, double y1, double z1,
                               double x2, double y2, double z2, float r, float g, float b) {
        LevelRenderer.addChainedFilledBoxVertices(pose, c, x1, y1, z1, x2, y2, z2, r, g, b, 0.6f);
    }
}
