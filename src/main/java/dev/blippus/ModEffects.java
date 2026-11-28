package dev.blippus;

import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, BlippusMod.MODID);

    public static final RegistryObject<MobEffect> HOSTING = EFFECTS.register("hosting", HostingEffect::new);

    private ModEffects() {}
}
