package dev.blippus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.blippus.BlippusMod;
import dev.blippus.BellyState;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Mudder's belly. A skin-colored bump on the front of the torso that grows with hosting.
 *
 * Hosting progress (0 to 100) is sent by the server to the player and everyone who can see them
 * (see Network and BellyState), so every player sees every belly.
 */
public class BlipBellyLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(BlippusMod.MODID, "belly"), "main");

    private final ModelPart belly;

    public BlipBellyLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                          EntityModelSet models) {
        super(parent);
        this.belly = models.bakeLayer(LAYER).getChild("belly");
    }

    /** UVs sample the lower front of the player's own torso skin, so the belly matches their shirt and skin. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(16, 22).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 6.0F, 4.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        int percent = BellyState.get(player.getUUID());
        if (percent < 0) return;

        float t = Mth.clamp(percent / 100.0F, 0.0F, 1.0F);
        float width = 0.60F + 0.45F * t;
        float height = 0.70F + 0.50F * t;
        float depth = 0.10F + 1.50F * t; // forward bulge: barely there at the start, round at term

        // Fetal movement: after a kick message, the belly pulses outward and wobbles for about a second.
        float age = BellyState.kickAge(player.getUUID());
        float side = 0.0F;
        float lift = 0.0F;
        if (age < 22.0F) {
            float fade = 1.0F - age / 22.0F;
            float pulse = Mth.sin(age * 0.9F) * fade;
            float kick = Math.max(0.0F, pulse);
            depth *= 1.0F + 0.22F * kick;
            width *= 1.0F + 0.05F * kick;
            height *= 1.0F - 0.03F * kick;
            side = pulse * 0.6F / 16.0F;
            lift = Mth.sin(age * 1.4F) * fade * 0.5F / 16.0F;
        }

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // Centered at about 8 px down the torso, sitting just in front of the torso's front face.
        pose.translate(side, (8.0F - 3.0F * height) / 16.0F + lift, -2.0F / 16.0F);
        pose.scale(width, height, depth);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
        belly.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
