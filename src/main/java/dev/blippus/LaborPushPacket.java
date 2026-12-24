package dev.blippus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the player clicked once while in labor. */
public record LaborPushPacket() {
    public static void encode(LaborPushPacket p, FriendlyByteBuf buf) {}

    public static LaborPushPacket decode(FriendlyByteBuf buf) {
        return new LaborPushPacket();
    }

    public static void handle(LaborPushPacket p, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || !HostingData.isInLabor(player)) return;
            // One push per game tick at most, so held-down autoclick bursts do not skip the effort.
            long now = player.level().getGameTime();
            if (now == lastPush(player)) return;
            setLastPush(player, now);
            HostingData.addPush(player);
        });
        ctx.setPacketHandled(true);
    }

    private static final java.util.Map<java.util.UUID, Long> LAST = new java.util.concurrent.ConcurrentHashMap<>();

    private static long lastPush(ServerPlayer p) {
        return LAST.getOrDefault(p.getUUID(), -1L);
    }

    private static void setLastPush(ServerPlayer p, long t) {
        LAST.put(p.getUUID(), t);
    }
}
