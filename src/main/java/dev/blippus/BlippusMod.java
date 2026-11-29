package dev.blippus;

import dev.blippus.entity.BabyBlip;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(BlippusMod.MODID)
public class BlippusMod {
    public static final String MODID = "blippus";

    public BlippusMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEffects.EFFECTS.register(bus);
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);

        bus.addListener(this::onAttributes);
        bus.addListener(this::onCreativeTab);

        Network.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BlippusConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(new HostingEvents());
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.BABY_BLIP.get(), BabyBlip.createAttributes().build());
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(ModItems.PRE_HOSTING_BLIP);
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.BABY_BLIP_SPAWN_EGG);
        }
    }
}
