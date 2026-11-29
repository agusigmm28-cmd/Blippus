package dev.blippus;

import dev.blippus.entity.BabyBlip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/**
 * Hosting state for one player, plus the two places where Blippus touches MinePreggo.
 *
 * State is stored in the player's PlayerPersisted tag, which Forge keeps across death.
 * MinePreggo is never linked against (its jar is obfuscated); it is reached only through
 * mob effect registry IDs and through the player NBT it saves.
 */
public final class HostingData {
    private static final String ROOT = "blippus_hosting";
    private static final String HOSTING = "Hosting";
    private static final String TICKS = "Ticks";
    private static final String COLOR = "Color";

    public static final int TICKS_PER_DAY = 24000;

    public enum Gender { FEMALE, MALE, UNKNOWN }

    private HostingData() {}

    // ----- state -----

    private static CompoundTag tag(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(ROOT, Tag.TAG_COMPOUND)) {
            persisted.put(ROOT, new CompoundTag());
        }
        return persisted.getCompound(ROOT);
    }

    /** Read-only lookup that never creates tags, so players who never host keep clean data. */
    private static CompoundTag tagIfPresent(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) return null;
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(ROOT, Tag.TAG_COMPOUND)) return null;
        return persisted.getCompound(ROOT);
    }

    public static boolean isHosting(Player player) {
        CompoundTag t = tagIfPresent(player);
        return t != null && t.getBoolean(HOSTING);
    }

    public static int ticks(Player player) {
        CompoundTag t = tagIfPresent(player);
        return t == null ? 0 : t.getInt(TICKS);
    }

    /** Effect level used to tell the client how far along hosting is: 10 + percent, so 10..110. */
    public static int bellyAmplifier(int ticks) {
        long pct = Math.min(100L, Math.max(0L, (long) ticks * 100L / totalTicks()));
        return 10 + (int) pct;
    }

    public static void setTicks(Player player, int ticks) {
        tag(player).putInt(TICKS, Math.max(0, ticks));
    }

    public static int totalTicks() {
        return BlippusConfig.HOSTING_DAYS.get() * TICKS_PER_DAY;
    }

    /** 1 to 6. Hosting is split into six equal months. */
    public static int month(int ticks) {
        int total = totalTicks();
        return Math.min(6, (int) ((long) ticks * 6L / total) + 1);
    }

    // ----- rules -----

    /** Returns a lang key explaining why the player cannot host, or null if they can. */
    public static String cannotHostReason(ServerPlayer player) {
        if (isHosting(player)) {
            return "msg.blippus.already_hosting";
        }
        if (BlippusConfig.REQUIRE_FEMALE.get()) {
            Gender gender = readMinepreggoGender(player);
            if (gender == Gender.MALE) return "msg.blippus.not_female";
            if (gender == Gender.UNKNOWN) return "msg.blippus.gender_unset";
        }
        return null;
    }

    /**
     * Reads the player's MinePreggo gender from the NBT its capability saves.
     * The key names come from reading the obfuscated jar, so this is a best guess:
     * an explicit "gender" string wins, otherwise the presence of female-only pregnancy data
     * counts as female. Anything else is UNKNOWN (MinePreggo's own default until chosen).
     */
    public static Gender readMinepreggoGender(ServerPlayer player) {
        CompoundTag caps = player.saveWithoutId(new CompoundTag()).getCompound("ForgeCaps");
        Gender result = Gender.UNKNOWN;
        for (String key : caps.getAllKeys()) {
            if (!key.startsWith("minepreggo:")) continue;
            Gender found = scanGender(caps.getCompound(key));
            if (found != Gender.UNKNOWN) {
                result = found;
                if (found == Gender.MALE) return found;
            }
        }
        return result;
    }

    private static Gender scanGender(CompoundTag tag) {
        Gender marker = Gender.UNKNOWN;
        for (String key : tag.getAllKeys()) {
            String lower = key.toLowerCase(Locale.ROOT);
            Tag value = tag.get(key);
            if (lower.contains("gender") && value instanceof StringTag s) {
                String v = s.getAsString().toUpperCase(Locale.ROOT);
                if (v.contains("FEMALE")) return Gender.FEMALE;
                if (v.contains("MALE")) return Gender.MALE;
            }
            if (value instanceof CompoundTag child) {
                Gender g = scanGender(child);
                if (g != Gender.UNKNOWN) return g;
            }
            if (lower.contains("pregnan")) {
                marker = Gender.FEMALE;
            }
        }
        return marker;
    }

    // ----- lifecycle -----

    public static void start(ServerPlayer player) {
        CompoundTag t = tag(player);
        t.putBoolean(HOSTING, true);
        t.putInt(TICKS, 0);
        t.putInt(COLOR, BabyBlip.rollColor(player.getRandom()));
        ensureIcon(player);
        player.displayClientMessage(Component.translatable("msg.blippus.started"), false);
    }

    public static void cancel(ServerPlayer player) {
        CompoundTag t = tag(player);
        t.putBoolean(HOSTING, false);
        t.putInt(TICKS, 0);
        player.removeEffect(ModEffects.HOSTING.get());
        Network.sendBelly(player, -1);
    }

    /** Keeps the Hosting effect present, with its level showing hosting progress (drives the belly size). */
    public static void ensureIcon(ServerPlayer player) {
        int amplifier = bellyAmplifier(ticks(player));
        MobEffectInstance current = player.getEffect(ModEffects.HOSTING.get());
        if (current != null && current.getAmplifier() == amplifier) return;
        if (current != null) player.removeEffect(ModEffects.HOSTING.get());
        player.addEffect(new MobEffectInstance(ModEffects.HOSTING.get(),
                MobEffectInstance.INFINITE_DURATION, amplifier, false, false, true));
        Network.sendBelly(player, amplifier - 10);
    }

    /** Resends this player's belly size to themselves and everyone nearby. */
    public static void syncBelly(ServerPlayer player) {
        Network.sendBelly(player, isHosting(player) ? bellyAmplifier(ticks(player)) - 10 : -1);
    }

    public static void giveBirth(ServerPlayer player) {
        int color = tag(player).getInt(COLOR);
        cancel(player);

        ServerLevel level = player.serverLevel();
        BabyBlip baby = ModEntities.BABY_BLIP.get().create(level);
        if (baby != null) {
            baby.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
            baby.setColor(color);
            baby.tame(player);
            level.addFreshEntity(baby);
        }

        // Make sure nothing from the symptom phase is left behind.
        clearBlippusEffects(player);

        SoundEvent cry = lookupSound("minepreggo", "player_birth_1");
        level.playSound(null, player.blockPosition(),
                cry != null ? cry : SoundEvents.AXOLOTL_SPLASH, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("msg.blippus.born"), false);
    }

    // ----- MinePreggo bridge -----

    /** Applies MinePreggo's effect with this path if present, else the vanilla fallback (may be null). */
    public static void applyMinepreggoEffect(ServerPlayer player, String path, MobEffect fallback, int duration, int amplifier) {
        MobEffect effect = null;
        if (BlippusConfig.USE_MINEPREGGO_EFFECTS.get() && BlippusConfig.MINEPREGGO_EFFECT_WHITELIST.get().contains(path)) {
            effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("minepreggo", path));
        }
        if (effect == null) effect = fallback;
        if (effect == null) return;
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
    }

    /** Effect IDs (MinePreggo namespace) that Blippus or its older versions may have applied, plus labor-pose ones. */
    private static final String[] CLEANUP = {
            "morning_sickness", "craving", "fetal_movement", "belly_pressure", "contraction",
            "postbirth", "lactation", "prebirth", "birth", "water_breaking", "birth_denial", "overdue"
    };

    /** Removes those MinePreggo effects and gets the player standing again. Used at birth and by /blippus unstick. */
    public static void clearBlippusEffects(ServerPlayer player) {
        for (String path : CLEANUP) {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("minepreggo", path));
            if (effect != null) player.removeEffect(effect);
        }
        if (player.isSleeping()) player.stopSleeping();
        player.setForcedPose(null);
        player.refreshDimensions();
    }

    public static SoundEvent lookupSound(String namespace, String path) {
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(namespace, path));
    }
}
