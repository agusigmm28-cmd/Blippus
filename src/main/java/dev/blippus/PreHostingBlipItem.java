package dev.blippus;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Edible. Eating it starts hosting for a female player who is not already hosting. */
public class PreHostingBlipItem extends Item {

    public PreHostingBlipItem(Properties properties) {
        super(properties.food(new FoodProperties.Builder()
                .nutrition(2)
                .saturationMod(0.2F)
                .alwaysEat()
                .build()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            String problem = HostingData.cannotHostReason(sp);
            // Holding the button after eating calls use() again once hosting already started: stay quiet then.
            if (problem != null && HostingData.isHosting(sp) && HostingData.ticks(sp) < 100) {
                return InteractionResultHolder.fail(stack);
            }
            if (problem != null) {
                sp.displayClientMessage(Component.translatable(problem), true);
                return InteractionResultHolder.fail(stack);
            }
        } else if (player.hasEffect(ModEffects.HOSTING.get())) {
            return InteractionResultHolder.fail(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp && HostingData.cannotHostReason(sp) == null) {
            HostingData.start(sp);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
