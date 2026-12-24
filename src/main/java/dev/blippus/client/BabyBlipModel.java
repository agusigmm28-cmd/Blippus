package dev.blippus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.blippus.BlippusMod;
import dev.blippus.entity.BabyBlip;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Newborn Blip. Rounder than a plain box: the head is a main block plus softened top, bottom and
 * cheek blocks, the body has a separate white diaper block, and hands are slightly bigger than
 * the arms. No nose, ears or tail (species canon).
 *
 * Texture is 64x64:
 *   head (0,0) 40x18, head top (0,18) 32x9, head bottom (0,27) 32x9, cheeks (0,36) 36x10,
 *   body (0,46) 20x9, diaper (20,46) 24x8, arm (44,46) 8x6, hand (52,46) 12x5, leg (12,56) 14x7
 */
public class BabyBlipModel extends EntityModel<BabyBlip> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(BlippusMod.MODID, "baby_blip"), "main");

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BabyBlipModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(0, 18).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 1.0F, 8.0F)
                .texOffs(0, 27).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 1.0F, 8.0F)
                .texOffs(0, 36).addBox(-6.0F, -6.0F, -3.0F, 12.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(20, 46).addBox(-3.5F, 2.0F, -2.5F, 7.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));

        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(44, 46).addBox(-2.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(52, 46).addBox(-2.5F, 3.5F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-3.0F, 16.5F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(44, 46).addBox(0.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(52, 46).addBox(-0.5F, 3.5F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(3.0F, 16.5F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(12, 56).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(-1.6F, 21.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(12, 56).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(1.6F, 21.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BabyBlip entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        // A newborn cannot walk. It sits upright with its legs out in front, like in the reference image.
        final float drop = 2.0F;
        head.y = 16.0F + drop;
        body.y = 16.0F + drop;
        rightArm.y = 16.5F + drop;
        leftArm.y = 16.5F + drop;
        rightLeg.y = 21.0F + drop;
        leftLeg.y = 21.0F + drop;

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.zRot = Mth.sin(ageInTicks * 0.06F) * 0.04F; // gentle sleepy sway

        rightLeg.xRot = -1.45F;
        leftLeg.xRot = -1.45F;
        rightLeg.yRot = -0.25F;
        leftLeg.yRot = 0.25F;

        // Little hands resting in its lap, with a tiny wiggle.
        float wiggle = Mth.sin(ageInTicks * 0.09F) * 0.05F;
        rightArm.xRot = -0.65F + wiggle;
        leftArm.xRot = -0.65F - wiggle;
        rightArm.zRot = 0.12F;
        leftArm.zRot = -0.12F;

        if (entity.isCrying()) {
            // Fussing: head shakes, arms flail, legs kick.
            head.zRot = Mth.sin(ageInTicks * 0.9F) * 0.10F;
            rightArm.xRot = -1.0F + Mth.sin(ageInTicks * 0.8F) * 0.45F;
            leftArm.xRot = -1.0F + Mth.sin(ageInTicks * 0.8F + Mth.PI) * 0.45F;
            rightArm.zRot = 0.35F;
            leftArm.zRot = -0.35F;
            rightLeg.xRot = -1.45F + Mth.sin(ageInTicks * 1.0F) * 0.18F;
            leftLeg.xRot = -1.45F + Mth.sin(ageInTicks * 1.0F + Mth.PI) * 0.18F;
        } else if (entity.isAsleep()) {
            // Dozing: head drooped forward and to the side, arms limp, slow breathing.
            head.yRot = 0.0F;
            head.xRot = 0.5F + Mth.sin(ageInTicks * 0.05F) * 0.03F;
            head.zRot = 0.14F;
            rightArm.xRot = -0.35F;
            leftArm.xRot = -0.35F;
            rightArm.zRot = 0.2F;
            leftArm.zRot = -0.2F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float r, float g, float b, float a) {
        head.render(pose, buffer, light, overlay, r, g, b, a);
        body.render(pose, buffer, light, overlay, r, g, b, a);
        rightArm.render(pose, buffer, light, overlay, r, g, b, a);
        leftArm.render(pose, buffer, light, overlay, r, g, b, a);
        rightLeg.render(pose, buffer, light, overlay, r, g, b, a);
        leftLeg.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
