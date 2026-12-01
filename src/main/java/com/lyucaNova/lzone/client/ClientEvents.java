/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client;

import com.lyucaNova.lzone.client.hud.HudStyles;
import com.lyucaNova.lzone.lzone;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    private ClientEvents() {}

    public static final KeyMapping NEXT_HUD = new KeyMapping("key.lzone.next_hud",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.lzone");
    public static final KeyMapping PREV_HUD = new KeyMapping("key.lzone.prev_hud",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, "key.categories.lzone");
    public static final KeyMapping NEXT_BORDER = new KeyMapping("key.lzone.next_border",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_BACKSLASH, "key.categories.lzone");

    public static final KeyMapping OPEN_MAP = new KeyMapping("key.lzone.open_map",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.lzone");
    public static final KeyMapping TOGGLE_MINIMAP = new KeyMapping("key.lzone.toggle_minimap",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.lzone");

    @Mod.EventBusSubscriber(modid = lzone.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(NEXT_HUD);
            event.register(PREV_HUD);
            event.register(NEXT_BORDER);
            event.register(OPEN_MAP);
            event.register(TOGGLE_MINIMAP);
        }

        @SubscribeEvent
        public static void onRenderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(com.lyucaNova.lzone.block.ModBlocks.FLAG_BE.get(),
                    com.lyucaNova.lzone.client.FlagBlockEntityRenderer::new);
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("hud", (gui, graphics, partialTick, width, height) ->
                    HudScale.run(graphics, width, height, HudStyles::render));
            event.registerAboveAll("wand", (gui, graphics, partialTick, width, height) ->
                    HudScale.run(graphics, width, height, WandHud::render));
            event.registerAboveAll("notices", (gui, graphics, partialTick, width, height) ->
                    HudScale.run(graphics, width, height, Notifications::render));
            event.registerAboveAll("minimap", (gui, graphics, partialTick, width, height) ->
                    HudScale.run(graphics, width, height, MiniMap::render));
            event.registerAboveAll("zonehud", (gui, graphics, partialTick, width, height) ->
                    HudScale.run(graphics, width, height, ZoneHud::render));
        }
    }

    @Mod.EventBusSubscriber(modid = lzone.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();

            while (NEXT_HUD.consumeClick()) {
                ClientSettings.hudStyle = (ClientSettings.hudStyle + 1) % (ClientSettings.HUD_COUNT + 1);
                show(mc, HudStyles.NAMES[ClientSettings.hudStyle]);
            }
            while (PREV_HUD.consumeClick()) {
                ClientSettings.hudStyle = (ClientSettings.hudStyle + ClientSettings.HUD_COUNT) % (ClientSettings.HUD_COUNT + 1);
                show(mc, HudStyles.NAMES[ClientSettings.hudStyle]);
            }
            while (OPEN_MAP.consumeClick()) {
                if (mc.screen == null && mc.player != null) mc.setScreen(new com.lyucaNova.lzone.client.screen.MapScreen());
            }
            while (TOGGLE_MINIMAP.consumeClick()) {
                ClientSettings.minimap = !ClientSettings.minimap;
                show(mc, ClientSettings.minimap ? "Мини-карта: включена" : "Мини-карта: выключена");
            }
            while (NEXT_BORDER.consumeClick()) {
                ClientSettings.borderStyle = (ClientSettings.borderStyle + 1) % (ClientSettings.BORDER_COUNT + 1);
                show(mc, BorderRenderer.NAMES[ClientSettings.borderStyle]);
            }
        }

        @SubscribeEvent
        public static void onScroll(net.minecraftforge.client.event.InputEvent.MouseScrollingEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null || mc.player == null) return;
            if (!(mc.player.getMainHandItem().getItem() instanceof com.lyucaNova.lzone.item.WandItem)) return;
            if (!net.minecraft.client.gui.screens.Screen.hasShiftDown() || !mc.player.hasPermissions(2)) return;

            event.setCanceled(true);
            WandTargeting.Hit hit = WandTargeting.pick(mc);
            if (hit == null) return;
            int dir = event.getScrollDelta() > 0 ? 1 : -1;
            if (hit.zone().equals(WandTargeting.SELECTION)) {
                com.lyucaNova.lzone.network.AdminPacket.send(com.lyucaNova.lzone.network.AdminPacket.Action.RESIZE_SELECTION,
                        "", "", hit.face(), dir);
            } else {
                com.lyucaNova.lzone.network.AdminPacket.send(com.lyucaNova.lzone.network.AdminPacket.Action.RESIZE_ZONE,
                        hit.zone(), "", hit.face(), dir);
            }
        }

        @SubscribeEvent
        public static void onGuiOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
            if (!event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_LIST.id())) return;
            Minecraft mc = Minecraft.getInstance();
            float k = TabFx.progress();
            if (k > 0.01f) {
                event.getGuiGraphics().fill(0, 0, event.getWindow().getGuiScaledWidth(),
                        event.getWindow().getGuiScaledHeight(), Math.round(k * 0x55) << 24);
            }
            if (!CustomTab.active(mc)) return;
            event.setCanceled(true);
            CustomTab.render(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
        }

        @SubscribeEvent
        public static void onRenderLevel(RenderLevelStageEvent event) {
            BorderRenderer.render(event);
        }

        private static void show(Minecraft mc, String text) {
            if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
        }
    }
}
