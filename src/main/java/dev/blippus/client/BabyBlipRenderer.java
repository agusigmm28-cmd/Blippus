package dev.blippus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.blippus.BlippusMod;
import dev.blippus.entity.BabyBlip;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public class BabyBlipRenderer extends MobRenderer<BabyBlip, BabyBlipModel> {

    public BabyBlipRenderer(EntityRendererProvider.Context context) {
        super(context, new BabyBlipModel(context.bakeLayer(BabyBlipModel.LAYER)), 0.25F);
    }

    @Override
    public void render(BabyBlip entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        if (entity.getVehicle() instanceof Player carrier) {
            // Hold the baby in front of the carrier's chest, facing them.
            float yaw = Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot) * Mth.DEG_TO_RAD;
            pose.pushPose();
            pose.translate(-Mth.sin(yaw) * 0.32D, 0.0D, Mth.cos(yaw) * 0.32D);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            super.render(entity, entityYaw, partialTick, pose, buffer, light);
            pose.popPose();
        } else {
            super.render(entity, entityYaw, partialTick, pose, buffer, light);
        }
    }

    @Override
    protected void scale(BabyBlip entity, PoseStack pose, float partialTick) {
        // The model is about one block tall; a newborn Blip is about 50 cm long.
        pose.scale(0.55F, 0.55F, 0.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(BabyBlip entity) {
        return new ResourceLocation(BlippusMod.MODID,
                "textures/entity/baby_blip_" + BabyBlip.COLOR_NAMES[entity.getColor()] + ".png");
    }
}
