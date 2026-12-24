package dev.blippus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String PROTOCOL = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BlippusMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private Network() {}

    public static void register() {
        CHANNEL.registerMessage(0, BellyPacket.class, BellyPacket::encode, BellyPacket::decode, BellyPacket::handle);
        CHANNEL.registerMessage(1, LaborPushPacket.class, LaborPushPacket::encode, LaborPushPacket::decode, LaborPushPacket::handle);
        CHANNEL.registerMessage(2, LaborStatePacket.class, LaborStatePacket::encode, LaborStatePacket::decode, LaborStatePacket::handle);
        CHANNEL.registerMessage(3, KickPacket.class, KickPacket::encode, KickPacket::decode, KickPacket::handle);
    }

    /** Sends a player's hosting progress to that player and everyone who can see them. */
    public static void sendBelly(ServerPlayer player, int percent) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new BellyPacket(player.getUUID(), percent));
    }

    /** Sends one player's hosting progress to a single viewer, e.g. when they come into view. */
    public static void sendBellyTo(ServerPlayer viewer, ServerPlayer about, int percent) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), new BellyPacket(about.getUUID(), percent));
    }

    public static void sendLabor(ServerPlayer player, boolean labor) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LaborStatePacket(labor));
    }

    /** Makes the belly of this player jiggle for them and everyone who can see them. */
    public static void sendKick(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new KickPacket(player.getUUID()));
    }

    /** Client to server: one click during labor. */
    public static void sendPush() {
        CHANNEL.sendToServer(new LaborPushPacket());
    }
}
