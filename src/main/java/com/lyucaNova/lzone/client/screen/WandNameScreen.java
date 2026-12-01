/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.screen;

import com.lyucaNova.lzone.client.hud.Ui;
import com.lyucaNova.lzone.network.AdminPacket;
import com.lyucaNova.lzone.network.AdminPacket.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WandNameScreen extends Screen {
    private static final int W = 250, H = 124;

    private final int[] corners;
    private boolean placeFlag;
    private EditBox nameBox;
    private FlatButton flagButton;
    private int x0, y0;

    public WandNameScreen(int[] corners, boolean placeFlagByDefault) {
        super(Component.literal("Новая зона"));
        this.corners = corners;
        this.placeFlag = placeFlagByDefault;
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;

        nameBox = new EditBox(font, x0 + 70, y0 + 52, 120, 16, Component.empty());
        nameBox.setMaxLength(16);
        nameBox.setFilter(s -> s.matches("[\\p{L}\\p{N}_-]*"));
        addRenderableWidget(nameBox);
        setInitialFocus(nameBox);

        flagButton = new FlatButton(x0 + 10, y0 + 74, 230, 16, Component.literal(flagLabel()), b -> {
            placeFlag = !placeFlag;
            flagButton.setMessage(Component.literal(flagLabel()));
        });
        addRenderableWidget(flagButton);

        addRenderableWidget(new FlatButton(x0 + 10, y0 + H - 26, 110, 18, Component.literal("Создать"), b -> create()).accent(0xFF3DD68C));
        addRenderableWidget(new FlatButton(x0 + 130, y0 + H - 26, 110, 18, Component.literal("Отмена"), b -> onClose()).accent(Ui.RED));
    }

    private String flagLabel() {
        return Ui.tr("lzone.name.give_flag", Ui.tr(placeFlag ? "lzone.yes" : "lzone.no"));
    }

    private void create() {
        String name = nameBox.getValue();
        if (name.isEmpty()) {
            if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("Введи название зоны"), true);
            return;
        }
        AdminPacket.send(Action.CREATE_ZONE, name, placeFlag ? "flag" : "", corners);
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { create(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void tick() { nameBox.tick(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        Ui.panel(g, x0, y0, W, H);
        Ui.text(g, "НОВАЯ ЗОНА", x0 + 10, y0 + 8, Ui.WHITE);

        int sx = Math.abs(corners[3] - corners[0]) + 1, sy = Math.abs(corners[4] - corners[1]) + 1, sz = Math.abs(corners[5] - corners[2]) + 1;
        Ui.text(g, "Размер: " + sx + " × " + sy + " × " + sz + " блоков", x0 + 10, y0 + 24, Ui.DIM);
        Ui.text(g, corners[0] + " " + corners[1] + " " + corners[2] + "  →  " + corners[3] + " " + corners[4] + " " + corners[5], x0 + 10, y0 + 36, Ui.DIM);
        Ui.text(g, "Название:", x0 + 10, y0 + 56, Ui.WHITE);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
