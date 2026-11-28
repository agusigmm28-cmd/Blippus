package dev.blippus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.blippus.BlippusMod;
import dev.blippus.ModEffects;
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
import net.minecraft.world.effect.MobEffectInstance;

/**
 * The Mudder's belly. A skin-colored bump on the front of the torso that grows with hosting.
 *
 * The server stores hosting progress as the Hosting effect's level: 10 + percent (10..110).
 * Minecraft only syncs a player's effects to that player, so for now the Mudder sees her own belly
 * (third person, F5) but other players on a server do not. That would need a small network packet.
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
        MobEffectInstance hosting = player.getEffect(ModEffects.HOSTING.get());
        if (hosting == null) return;

        float t = Mth.clamp((hosting.getAmplifier() - 10) / 100.0F, 0.0F, 1.0F);
        float width = 0.60F + 0.45F * t;
        float height = 0.70F + 0.50F * t;
        float depth = 0.10F + 1.50F * t; // forward bulge: barely there at the start, round at term

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // Centered at about 8 px down the torso, sitting just in front of the torso's front face.
        pose.translate(0.0F, (8.0F - 3.0F * height) / 16.0F, -2.0F / 16.0F);
        pose.scale(width, height, depth);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation()));
        belly.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
