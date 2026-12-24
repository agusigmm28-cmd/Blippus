package dev.blippus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.blippus.BlippusMod;
import dev.blippus.entity.BabyBlip;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BabyBlipRenderer extends MobRenderer<BabyBlip, BabyBlipModel> {

    public BabyBlipRenderer(EntityRendererProvider.Context context) {
        super(context, new BabyBlipModel(context.bakeLayer(BabyBlipModel.LAYER)), 0.25F);
    }

    @Override
    protected void scale(BabyBlip entity, PoseStack pose, float partialTick) {
        // The model is about one block tall; a newborn Blip is about 50 cm long.
        pose.scale(0.55F, 0.55F, 0.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(BabyBlip entity) {
        return new ResourceLocation(BlippusMod.MODID,
                "textures/entity/baby_blip_" + BabyBlip.COLOR_NAMES[entity.getColor()]
                        + (entity.isCrying() ? "_cry" : entity.isAsleep() ? "_sleep" : "") + ".png");
    }
}
