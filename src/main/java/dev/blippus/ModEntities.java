package dev.blippus;

import dev.blippus.entity.BabyBlip;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BlippusMod.MODID);

    // Newborns are about 50 cm long, so the hitbox is small.
    public static final RegistryObject<EntityType<BabyBlip>> BABY_BLIP = ENTITIES.register("baby_blip",
            () -> EntityType.Builder.of(BabyBlip::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.55F)
                    .clientTrackingRange(8)
                    .build("baby_blip"));

    private ModEntities() {}
}
