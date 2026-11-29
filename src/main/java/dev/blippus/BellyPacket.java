package dev.blippus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Tells clients how far along a player's hosting is: 0 to 100, or -1 for not hosting. */
public record BellyPacket(UUID player, int percent) {

    public static void encode(BellyPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.player);
        buf.writeVarInt(packet.percent + 1); // -1 becomes 0 so it stays a small positive number
    }

    public static BellyPacket decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        int percent = buf.readVarInt() - 1;
        return new BellyPacket(id, percent);
    }

    public static void handle(BellyPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> BellyState.set(packet.player, packet.percent));
        ctx.setPacketHandled(true);
    }
}
