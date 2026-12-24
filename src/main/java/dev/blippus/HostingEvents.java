package dev.blippus;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class HostingEvents {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!HostingData.isHosting(player)) return;

        // Labor: the clock stops, the player cannot move and has to click to push.
        if (HostingData.isInLabor(player)) {
            player.setSprinting(false);
            if (player.tickCount % 20 == 0) {
                HostingData.applyHeavy(player, true);
                HostingData.ensureIcon(player);
            }
            return;
        }

        int ticks = HostingData.ticks(player) + 1;
        HostingData.setTicks(player, ticks);
        int total = HostingData.totalTicks();

        if (player.tickCount % 20 == 0) {
            HostingData.ensureIcon(player); // milk or death can remove the icon; the real state is in NBT
            Symptoms.tick(player, ticks, total);
            checkShields(player, ticks);
            blockMenstruation(player);
            if (HostingData.isHeavyStage(ticks)) HostingData.applyHeavy(player, false);
            if (player.tickCount % 100 == 0) checkGender(player);
        }
        if (ticks >= total) {
            HostingData.startLabor(player);
        }
    }

    // ----- MinePreggo: no periods while hosting, and a gender change ends hosting -----

    private static boolean isMenstruation(MobEffect effect) {
        ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(effect);
        return key != null && key.getNamespace().equals("minepreggo") && key.getPath().equals("menstruation");
    }

    @SubscribeEvent
    public void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof ServerPlayer player && HostingData.isHosting(player)
                && isMenstruation(event.getEffectInstance().getEffect())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Backup for the event above: removes the effect if it got on anyway. */
    private static void blockMenstruation(ServerPlayer player) {
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("minepreggo", "menstruation"));
        if (effect != null && player.hasEffect(effect)) player.removeEffect(effect);
    }

    /** Only a definite male reading ends hosting; unknown readings never do. */
    private static void checkGender(ServerPlayer player) {
        if (BlippusConfig.REQUIRE_FEMALE.get() && HostingData.readMinepreggoGender(player) == HostingData.Gender.MALE) {
            HostingData.cancel(player);
            player.sendSystemMessage(Component.translatable("msg.blippus.gender_changed"));
        }
    }

    // ----- Scientific Illager (MinePreggo) sells the Pre-hosting Blip -----

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getTarget() instanceof Merchant merchant)) return;
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(event.getTarget().getType());
        if (key == null || !key.getNamespace().equals("minepreggo") || !key.getPath().equals("scientific_illager")) return;
        MerchantOffers offers = merchant.getOffers();
        if (offers == null) return;
        for (MerchantOffer offer : offers) {
            if (offer.getResult().is(ModItems.PRE_HOSTING_BLIP.get())) return;
        }
        offers.add(new MerchantOffer(new ItemStack(Items.EMERALD, 24), new ItemStack(ModItems.PRE_HOSTING_BLIP.get()),
                3, 0, 0.05F));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && HostingData.isHosting(player)) {
            HostingData.ensureIcon(player);
            HostingData.syncBelly(player);
            Network.sendLabor(player, HostingData.isInLabor(player));
        }
    }

    // ----- MinePreggo belly shields: only the size that matches the belly can be worn -----

    /**
     * Right-clicking a MinePreggo belly shield while hosting is handled here instead of by MinePreggo,
     * whose own check says "you are not pregnant". Not hosting: MinePreggo handles it as usual.
     */
    @SubscribeEvent
    public void onUseItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        int size = HostingData.shieldSizeOf(stack);
        if (size < 0) return;

        boolean client = event.getLevel().isClientSide;
        int percent;
        if (client) {
            percent = BellyState.get(player.getUUID());
        } else {
            percent = HostingData.isHosting(player) ? HostingData.bellyAmplifier(HostingData.ticks(player)) - 10 : -1;
        }
        if (percent < 0) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (client || !(player instanceof ServerPlayer sp) || !(stack.getItem() instanceof ArmorItem armor)) return;

        int needed = HostingData.shieldSizeFor(percent);
        if (needed < 0) {
            sp.displayClientMessage(Component.translatable("msg.blippus.shield_too_early"), true);
            return;
        }
        if (needed != size) {
            sp.displayClientMessage(Component.translatable("msg.blippus.shield_wrong_size", needed), true);
            return;
        }

        EquipmentSlot slot = armor.getEquipmentSlot();
        ItemStack previous = sp.getItemBySlot(slot);
        ItemStack worn = stack.copy();
        worn.setCount(1);
        sp.setItemSlot(slot, worn);
        stack.shrink(1);
        if (!previous.isEmpty()) {
            sp.getInventory().placeItemBackInInventory(previous);
        }
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1.0F, 1.0F);
        sp.displayClientMessage(Component.translatable("msg.blippus.shield_on"), true);
    }

    /** Once per second: a worn shield pops off if the belly has outgrown it. */
    private static void checkShields(ServerPlayer player, int ticks) {
        int needed = HostingData.shieldSizeFor(HostingData.bellyAmplifier(ticks) - 10);
        if (HostingData.removeShields(player, needed)) {
            if (needed >= 0) {
                player.displayClientMessage(Component.translatable("msg.blippus.shield_outgrown", needed), false);
            } else {
                player.displayClientMessage(Component.translatable("msg.blippus.shield_too_early"), false);
            }
        }
    }

    /** Dying while hosting ends it. Totem of Undying stops the death, so this event never fires for it. */
    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && BlippusConfig.LOSE_ON_DEATH.get() && HostingData.isHosting(player)) {
            HostingData.cancel(player);
            player.sendSystemMessage(Component.translatable("msg.blippus.lost"));
        }
    }

    /** Makes sure everyone sees the right belly (or none) after a respawn. */
    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Safety net: a death that skipped onDeath still ends hosting.
            if (!event.isEndConquered() && BlippusConfig.LOSE_ON_DEATH.get() && HostingData.isHosting(player)) {
                HostingData.cancel(player);
                player.sendSystemMessage(Component.translatable("msg.blippus.lost"));
            }
            HostingData.syncBelly(player);
            Network.sendLabor(player, HostingData.isInLabor(player));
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
                .then(Commands.literal("shield")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> shield(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("birth")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> birth(c.getSource(), EntityArgument.getPlayer(c, "player")))))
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

    private static int shield(CommandSourceStack src, ServerPlayer p) {
        if (!HostingData.isHosting(p)) {
            src.sendFailure(Component.translatable("commands.blippus.status.not_hosting", p.getDisplayName()));
            return 0;
        }
        int needed = HostingData.shieldSizeFor(HostingData.bellyAmplifier(HostingData.ticks(p)) - 10);
        if (needed < 0) {
            src.sendSuccess(() -> Component.translatable("commands.blippus.shield_none", p.getDisplayName()), false);
        } else {
            src.sendSuccess(() -> Component.translatable("commands.blippus.shield_size", p.getDisplayName(), needed), false);
        }
        return 1;
    }

    private static int birth(CommandSourceStack src, ServerPlayer p) {
        if (!HostingData.isHosting(p)) {
            src.sendFailure(Component.translatable("commands.blippus.status.not_hosting", p.getDisplayName()));
            return 0;
        }
        HostingData.giveBirth(p);
        src.sendSuccess(() -> Component.translatable("commands.blippus.birth", p.getDisplayName()), true);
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
