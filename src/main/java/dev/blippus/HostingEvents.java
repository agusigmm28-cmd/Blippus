package dev.blippus;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class HostingEvents {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!HostingData.isHosting(player)) return;

        int ticks = HostingData.ticks(player) + 1;
        HostingData.setTicks(player, ticks);
        int total = HostingData.totalTicks();

        if (player.tickCount % 20 == 0) {
            HostingData.ensureIcon(player); // milk or death can remove the icon; the real state is in NBT
            Symptoms.tick(player, ticks, total);
        }
        if (ticks >= total) {
            HostingData.giveBirth(player);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && HostingData.isHosting(player)) {
            HostingData.ensureIcon(player);
            HostingData.syncBelly(player);
        }
    }

    /** When another player comes into view, tell them if this player is hosting. */
    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer
                && HostingData.isHosting(target)) {
            Network.sendBellyTo(viewer, target, HostingData.bellyAmplifier(HostingData.ticks(target)) - 10);
        }
    }

    // ----- /blippus (ops only) for testing, since 30 days is long -----

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("blippus").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> status(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("start")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> start(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("unstick")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> unstick(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> cancel(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("advance")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 1000))
                                        .executes(c -> advance(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                                IntegerArgumentType.getInteger(c, "days")))))));
    }

    private static int status(CommandSourceStack src, ServerPlayer p) {
        if (!HostingData.isHosting(p)) {
            src.sendSuccess(() -> Component.translatable("commands.blippus.status.not_hosting", p.getDisplayName()), false);
            return 0;
        }
        int ticks = HostingData.ticks(p);
        src.sendSuccess(() -> Component.translatable("commands.blippus.status.hosting", p.getDisplayName(),
                ticks / HostingData.TICKS_PER_DAY, BlippusConfig.HOSTING_DAYS.get(), HostingData.month(ticks)), false);
        return 1;
    }

    private static int start(CommandSourceStack src, ServerPlayer p) {
        if (HostingData.cannotHostReason(p) != null) {
            src.sendFailure(Component.translatable("commands.blippus.refused", p.getDisplayName()));
            return 0;
        }
        HostingData.start(p);
        src.sendSuccess(() -> Component.translatable("commands.blippus.started", p.getDisplayName()), true);
        return 1;
    }

    private static int unstick(CommandSourceStack src, ServerPlayer p) {
        HostingData.clearBlippusEffects(p);
        src.sendSuccess(() -> Component.translatable("commands.blippus.unstuck", p.getDisplayName()), true);
        return 1;
    }

    private static int cancel(CommandSourceStack src, ServerPlayer p) {
        HostingData.cancel(p);
        src.sendSuccess(() -> Component.translatable("commands.blippus.cancelled", p.getDisplayName()), true);
        return 1;
    }

    private static int advance(CommandSourceStack src, ServerPlayer p, int days) {
        if (!HostingData.isHosting(p)) {
            src.sendFailure(Component.translatable("commands.blippus.status.not_hosting", p.getDisplayName()));
            return 0;
        }
        HostingData.setTicks(p, HostingData.ticks(p) + days * HostingData.TICKS_PER_DAY);
        src.sendSuccess(() -> Component.translatable("commands.blippus.advanced", p.getDisplayName(), days), true);
        return 1;
    }
}
