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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
    private static final String LABOR = "Labor";
    private static final String PUSHES = "Pushes";
    private static final String HOSTED_BEFORE = "HostedBefore";

    /** Number of clicks needed to push the Blip out. */
    public static final int PUSHES_NEEDED = 200;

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
        t.putBoolean(LABOR, false);
        t.putInt(PUSHES, 0);
        boolean again = t.getBoolean(HOSTED_BEFORE);
        ensureIcon(player);
        player.displayClientMessage(Component.translatable(again ? "msg.blippus.started_again" : "msg.blippus.started"), false);
    }

    public static void cancel(ServerPlayer player) {
        CompoundTag t = tag(player);
        t.putBoolean(HOSTING, false);
        t.putInt(TICKS, 0);
        t.putBoolean(LABOR, false);
        t.putInt(PUSHES, 0);
        t.putBoolean(HOSTED_BEFORE, true);
        player.removeEffect(ModEffects.HOSTING.get());
        clearHeavy(player);
        Network.sendLabor(player, false);
        removeShields(player);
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
        cancel(player); // also ends labor, clears the slowness and marks that this player hosted before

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

    // ----- slowness (day 20 on) and labor -----

    public static boolean isInLabor(Player player) {
        CompoundTag t = tagIfPresent(player);
        return t != null && t.getBoolean(HOSTING) && t.getBoolean(LABOR);
    }

    public static int pushes(Player player) {
        CompoundTag t = tagIfPresent(player);
        return t == null ? 0 : t.getInt(PUSHES);
    }

    /** Hosting reached its end: the player can no longer move and has to push. */
    public static void startLabor(ServerPlayer player) {
        CompoundTag t = tag(player);
        t.putBoolean(LABOR, true);
        t.putInt(PUSHES, 0);
        applyHeavy(player, true);
        Network.sendLabor(player, true);
        player.displayClientMessage(Component.translatable("msg.blippus.labor_start"), false);
    }

    /** Counts one click. Returns true when the last push was made and the Blip is born. */
    public static boolean addPush(ServerPlayer player) {
        CompoundTag t = tag(player);
        int n = t.getInt(PUSHES) + 1;
        t.putInt(PUSHES, n);
        if (n >= PUSHES_NEEDED) {
            giveBirth(player);
            return true;
        }
        player.displayClientMessage(Component.translatable("msg.blippus.labor_push", n, PUSHES_NEEDED), true);
        if (n % 20 == 0) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.AXOLOTL_HURT,
                    SoundSource.PLAYERS, 0.5F, 0.8F);
        }
        return false;
    }

    /** Permanent Slowness I from day 20 of 30 (two thirds) until birth; frozen in place during labor. */
    public static void applyHeavy(ServerPlayer player, boolean labor) {
        int amplifier = labor ? 6 : 0;
        MobEffectInstance cur = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (cur != null && cur.isInfiniteDuration() && cur.getAmplifier() == amplifier) return;
        if (cur != null && cur.isInfiniteDuration()) player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        else if (cur != null && cur.getAmplifier() >= amplifier) return; // someone else's stronger slowness
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                MobEffectInstance.INFINITE_DURATION, amplifier, false, false, true));
    }

    /** Removes the permanent slowness this mod added (only endless ones, so other slowness is left alone). */
    public static void clearHeavy(ServerPlayer player) {
        MobEffectInstance cur = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (cur != null && cur.isInfiniteDuration()) player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    public static boolean isHeavyStage(int ticks) {
        return (long) ticks * 3L >= (long) totalTicks() * 2L;
    }

    // ----- MinePreggo belly shields -----

    private static final String SHIELD_PREFIX = "belly_shield_p";

    /** Which shield size fits at this hosting progress. The Blippus belly only reaches P5; -1 means none fits yet. */
    public static int shieldSizeFor(int percent) {
        return percent >= BlippusConfig.SHIELD_P5_START_PERCENT.get() ? 5 : -1;
    }

    /** The size (5 to 10) of a MinePreggo belly shield item, or -1 if the stack is not one. Uses only the registry name. */
    public static int shieldSizeOf(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.getNamespace().equals("minepreggo") || !key.getPath().startsWith(SHIELD_PREFIX)) return -1;
        try {
            return Integer.parseInt(key.getPath().substring(SHIELD_PREFIX.length()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Moves any worn MinePreggo belly shield into the inventory. */
    public static boolean removeShields(ServerPlayer player) {
        return removeShields(player, -2);
    }

    /** Moves worn belly shields into the inventory, except one of the size to keep (-2 keeps none). */
    public static boolean removeShields(ServerPlayer player, int keepSize) {
        boolean removed = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            ItemStack worn = player.getItemBySlot(slot);
            int size = shieldSizeOf(worn);
            if (size >= 0 && size != keepSize) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(worn);
                removed = true;
            }
        }
        return removed;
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
