package dev.blippus.client;

import dev.blippus.BlippusMod;
import dev.blippus.ModEntities;
import dev.blippus.ModItems;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = BlippusMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BabyBlipModel.LAYER, BabyBlipModel::createBodyLayer);
        event.registerLayerDefinition(BlipBellyLayer.LAYER, BlipBellyLayer::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BABY_BLIP.get(), BabyBlipRenderer::new);
    }

    /** Adds the growing belly to every player skin type (default and slim arms). */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new BlipBellyLayer(renderer, event.getEntityModels()));
            }
        }
    }

    /** Lets the held-baby item pick the sprite that matches the baby's color. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.HELD_BABY_BLIP.get(),
                new ResourceLocation(BlippusMod.MODID, "color"),
                (stack, level, entity, seed) -> {
                    CompoundTag baby = stack.getTagElement("Blip");
                    return baby == null ? 0.0F : baby.getInt("Color") * 0.1F;
                }));
    }
}
