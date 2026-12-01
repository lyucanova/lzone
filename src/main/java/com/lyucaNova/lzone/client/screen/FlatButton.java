/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.client.screen;

import com.lyucaNova.lzone.client.hud.Ui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class FlatButton extends Button {
    private int accent = 0xFF3E9BFF;
    private boolean selected = false;

    public FlatButton(int x, int y, int w, int h, Component label, OnPress onPress) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
    }

    public FlatButton accent(int color) { this.accent = color; return this; }
    public FlatButton selected(boolean value) { this.selected = value; return this; }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean hover = active && isHoveredOrFocused();
        int bg = selected ? Ui.alpha(accent, 0x90) : hover ? 0xFF2A323C : 0xFF1B2128;
        Ui.rounded(g, getX(), getY(), width, height, bg);
        Ui.roundedOutline(g, getX(), getY(), width, height, selected || hover ? Ui.alpha(accent, 0xAA) : 0x30FFFFFF);
        if (hover || selected) g.fill(getX() + 2, getY() + height - 2, getX() + width - 2, getY() + height - 1, accent);

        String text = getMessage().getString();
        int color = !active ? 0xFF6A717B : (selected || hover) ? Ui.WHITE : Ui.DIM;
        Ui.centered(g, text, getX() + width / 2, getY() + (height - 8) / 2, color);
    }
}
