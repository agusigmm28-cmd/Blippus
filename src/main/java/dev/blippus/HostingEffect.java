package dev.blippus;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Icon-only marker so the player can see they are hosting. The real state lives in HostingData. */
public class HostingEffect extends MobEffect {
    public HostingEffect() {
        super(MobEffectCategory.NEUTRAL, 0x9BE58A);
    }
}
