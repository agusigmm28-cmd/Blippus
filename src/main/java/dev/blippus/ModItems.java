package dev.blippus;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, BlippusMod.MODID);

    public static final RegistryObject<Item> PRE_HOSTING_BLIP = ITEMS.register("pre_hosting_blip",
            () -> new PreHostingBlipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> BABY_BLIP_SPAWN_EGG = ITEMS.register("baby_blip_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BABY_BLIP, 0x9BE58A, 0x4F9A50, new Item.Properties()));

    private ModItems() {}
}
