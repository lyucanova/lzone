/*
 * LZone
 * Copyright (c) 2026 lyucaNova. MIT License.
 * https://github.com/lyucanova/lzone
 */
package com.lyucaNova.lzone.network;

import com.lyucaNova.lzone.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class AlliesPacket {
    public record Ally(String name, String dimension, double x, double y, double z, float yaw) {}

    public final List<Ally> allies;

    public AlliesPacket(List<Ally> allies) { this.allies = allies; }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(allies.size());
        for (Ally a : allies) {
            buf.writeUtf(a.name());
            buf.writeUtf(a.dimension());
            buf.writeDouble(a.x());
            buf.writeDouble(a.y());
            buf.writeDouble(a.z());
            buf.writeFloat(a.yaw());
        }
    }

    public static AlliesPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Ally> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new Ally(buf.readUtf(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat()));
        }
        return new AlliesPacket(list);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientState.allies = allies);
        ctx.get().setPacketHandled(true);
    }
}
