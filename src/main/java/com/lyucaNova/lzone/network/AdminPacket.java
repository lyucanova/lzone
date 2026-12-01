/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.network;

import com.lyucaNova.lzone.battle.AdminActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AdminPacket {
    public enum Action { START, STOP, SET_COUNTRY, SET_TEAM, CREATE_ZONE, REMOVE_ZONE, UPDATE_ZONE, GIVE_FLAG, SET_COLOR, RESIZE_ZONE, RANDOMIZE_TEAMS, RESIZE_SELECTION, SET_GHOST }

    public final Action action;
    public final String s1;
    public final String s2;
    public final int[] n;

    public AdminPacket(Action action, String s1, String s2, int... numbers) {
        this.action = action;
        this.s1 = s1;
        this.s2 = s2;
        this.n = new int[6];
        System.arraycopy(numbers, 0, this.n, 0, Math.min(6, numbers.length));
    }

    public static void send(Action action, String s1, String s2, int... numbers) {
        ModNetwork.CHANNEL.sendToServer(new AdminPacket(action, s1, s2, numbers));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(s1);
        buf.writeUtf(s2);
        for (int v : n) buf.writeInt(v);
    }

    public static AdminPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        String s1 = buf.readUtf(64);
        String s2 = buf.readUtf(64);
        int[] n = new int[6];
        for (int i = 0; i < 6; i++) n[i] = buf.readInt();
        return new AdminPacket(action, s1, s2, n);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) AdminActions.handle(sender, this);
        });
        ctx.get().setPacketHandled(true);
    }
}
