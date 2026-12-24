package dev.blippus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: tells the player whether they are in labor (so the client freezes movement and counts clicks). */
public record LaborStatePacket(boolean labor) {
    public static void encode(LaborStatePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.labor);
    }

    public static LaborStatePacket decode(FriendlyByteBuf buf) {
        return new LaborStatePacket(buf.readBoolean());
    }

    public static void handle(LaborStatePacket p, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> BellyState.setLabor(p.labor));
        ctx.setPacketHandled(true);
    }
}
