package dev.blippus;

import dev.blippus.entity.BabyBlip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Your Blip, held in your hand. It stores the whole baby (color, health, name, owner) and puts
 * it back down where you click. Works like a bucketed mob, so it is the same on every screen.
 */
public class HeldBabyBlipItem extends Item {

    public HeldBabyBlipItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        return putDown(context.getLevel(), player, context.getItemInHand(), Vec3.atBottomCenterOf(pos));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 look = player.getLookAngle();
        Vec3 pos = player.position().add(look.x * 0.8D, 0.0D, look.z * 0.8D);
        InteractionResult result = putDown(level, player, stack, pos);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    private static InteractionResult putDown(Level level, Player player, ItemStack stack, Vec3 pos) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;

        BabyBlip baby = ModEntities.BABY_BLIP.get().create(server);
        if (baby == null) return InteractionResult.FAIL;

        CompoundTag saved = stack.getTagElement("Blip");
        if (saved != null) {
            baby.load(saved.copy());
        }
        baby.setUUID(UUID.randomUUID()); // the picked-up original is gone, but never risk a duplicate id
        baby.moveTo(pos.x, pos.y, pos.z, player.getYRot() + 180.0F, 0.0F);
        baby.setDeltaMovement(Vec3.ZERO);
        if (!server.noCollision(baby)) {
            baby.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot() + 180.0F, 0.0F);
        }
        server.addFreshEntity(baby);

        server.playSound(null, baby.blockPosition(), SoundEvents.AXOLOTL_IDLE_AIR, SoundSource.NEUTRAL, 0.6F, 1.6F);
        server.sendParticles(ParticleTypes.HEART, baby.getX(), baby.getY() + 0.5D, baby.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.0D);
        player.displayClientMessage(Component.translatable("msg.blippus.put_down"), true);
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getEntityLifespan(ItemStack itemStack, Level level) {
        return Integer.MAX_VALUE; // a dropped baby must never despawn
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.blippus.held").withStyle(ChatFormatting.GRAY));
    }
}
