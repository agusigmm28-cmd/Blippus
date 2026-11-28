package dev.blippus;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;

/**
 * Symptoms, called once per second while hosting.
 *
 * Kept deliberately mild: the species notes say hosting disrupts hormones less than human
 * pregnancy and labor waves are less intense, so there is no depression-style effect and
 * nothing that hurts the player. Months run 1 to 6 across the hosting time.
 */
public final class Symptoms {
    /** Contractions start in the last half day of hosting. */
    private static final int LABOR_WINDOW_TICKS = HostingData.TICKS_PER_DAY / 2;

    private Symptoms() {}

    private static boolean chance(RandomSource random, double perSecond) {
        return random.nextDouble() < perSecond * BlippusConfig.SYMPTOM_INTENSITY.get();
    }

    public static void tick(ServerPlayer player, int ticks, int total) {
        RandomSource random = player.getRandom();
        int month = HostingData.month(ticks);

        // The Exchanger draws on the Mudder's resources, a little more each month.
        if (month >= 2) {
            player.causeFoodExhaustion(0.004F * month);
        }

        // Months 2-3: queasiness.
        if (month >= 2 && month <= 3 && chance(random, 1.0 / 200.0)) {
            HostingData.applyMinepreggoEffect(player, "morning_sickness", MobEffects.CONFUSION, 160, 0);
        }

        // Months 3-6: the Blip moves and sometimes chirps.
        if (month >= 3 && chance(random, 1.0 / 120.0)) {
            HostingData.applyMinepreggoEffect(player, "fetal_movement", null, 100, 0);
            boolean chirp = random.nextInt(3) == 0;
            player.displayClientMessage(Component.translatable(chirp ? "msg.blippus.chirp" : "msg.blippus.movement"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.AXOLOTL_IDLE_AIR,
                    SoundSource.PLAYERS, 0.35F, 1.7F);
        }

        // Months 4-6: hunger.
        if (month >= 4 && chance(random, 1.0 / 300.0)) {
            HostingData.applyMinepreggoEffect(player, "craving", MobEffects.HUNGER, 400, 0);
            player.displayClientMessage(Component.translatable("msg.blippus.hunger"), true);
        }

        // Months 5-6: the stomach feels heavy.
        if (month >= 5 && chance(random, 1.0 / 240.0)) {
            HostingData.applyMinepreggoEffect(player, "belly_pressure", MobEffects.MOVEMENT_SLOWDOWN, 200, 0);
            player.displayClientMessage(Component.translatable("msg.blippus.pressure"), true);
        }

        // Final half day: stomach-pressure waves leading up to birth.
        if (total - ticks <= LABOR_WINDOW_TICKS && chance(random, 1.0 / 45.0)) {
            HostingData.applyMinepreggoEffect(player, "contraction", MobEffects.MOVEMENT_SLOWDOWN, 100, 1);
            player.displayClientMessage(Component.translatable("msg.blippus.contraction"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.AXOLOTL_HURT,
                    SoundSource.PLAYERS, 0.4F, 0.8F);
        }
    }
}
