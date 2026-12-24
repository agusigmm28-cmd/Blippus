package dev.blippus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server to client: the Blip inside this player just kicked, so their belly should jiggle. */
public record KickPacket(UUID player) {
    public static void encode(KickPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.player);
    }

    public static KickPacket decode(FriendlyByteBuf buf) {
        return new KickPacket(buf.readUUID());
    }

    public static void handle(KickPacket p, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> BellyState.kick(p.player));
        ctx.setPacketHandled(true);
    }
}
