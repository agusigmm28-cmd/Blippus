package dev.blippus;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class BlippusConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue HOSTING_DAYS;
    public static final ForgeConfigSpec.BooleanValue REQUIRE_FEMALE;
    public static final ForgeConfigSpec.BooleanValue LOSE_ON_DEATH;
    public static final ForgeConfigSpec.IntValue SHIELD_P5_START_PERCENT;
    public static final ForgeConfigSpec.BooleanValue USE_MINEPREGGO_LACTATION;
    public static final ForgeConfigSpec.BooleanValue USE_MINEPREGGO_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue SYMPTOM_INTENSITY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MINEPREGGO_EFFECT_WHITELIST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("hosting");
        HOSTING_DAYS = b.comment("Length of hosting in Minecraft days (24000 ticks each). Only counts while the player is online.")
                .defineInRange("hostingDays", 30, 6, 1000);
        REQUIRE_FEMALE = b.comment("Only players whose MinePreggo gender is female can host.")
                .define("requireFemale", true);
        LOSE_ON_DEATH = b.comment("If true, a hosting player who dies loses the Blip and hosting ends. A Totem of Undying still saves it.")
                .define("loseOnDeath", true);
        SHIELD_P5_START_PERCENT = b.comment("The Blippus belly only ever reaches MinePreggo's P5 size. This is the hosting progress (percent) from which the P5 belly shield fits. No other shield size can be worn while hosting. 70 means day 21 of 30.")
                .defineInRange("shieldP5StartPercent", 70, 0, 100);
        b.pop();
        b.push("symptoms");
        USE_MINEPREGGO_LACTATION = b.comment("Rarely during hosting (month 3 on) the player lactates for 20-30 seconds. If true, MinePreggo's own Lactation effect is used when it exists. Set to false if it causes any trouble.")
                .define("useMinepreggoLactation", true);
        USE_MINEPREGGO_EFFECTS = b.comment("Use MinePreggo's own symptom effects (morning sickness, craving, contraction...) when they exist. Vanilla fallbacks are used otherwise.")
                .define("useMinepreggoEffects", true);
        MINEPREGGO_EFFECT_WHITELIST = b.comment("MinePreggo effect names Blippus may apply, for example [\"morning_sickness\"]. Empty by default: MinePreggo's craving and labor effects are tied to its own pregnancy data and can break hunger or leave the player lying down. Plain Minecraft effects are used instead.")
                .defineList("minepreggoEffectWhitelist", List.of(), o -> o instanceof String);
        SYMPTOM_INTENSITY = b.comment("Multiplier for how often symptoms happen. 0 turns random symptoms off.")
                .defineInRange("symptomIntensity", 1.0, 0.0, 5.0);
        b.pop();
        SPEC = b.build();
    }

    private BlippusConfig() {}
}
