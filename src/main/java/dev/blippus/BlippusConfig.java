package dev.blippus;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class BlippusConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue HOSTING_DAYS;
    public static final ForgeConfigSpec.BooleanValue REQUIRE_FEMALE;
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
        b.pop();
        b.push("symptoms");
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
