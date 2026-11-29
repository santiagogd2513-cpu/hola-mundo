package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrailerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class TrailerLogsModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_logs"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerLogsModel(ModelPart root) {
      this.root = root;
      ModelPart body = root.getChild("body");
      this.legs = body.getChild("legs");
      this.wheels = new ModelPart[]{body.getChild("wheel_0l"), body.getChild("wheel_0r"), body.getChild("wheel_1l"), body.getChild("wheel_1r")};
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(164, 232)
            .addBox(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .texOffs(84, 198)
            .addBox(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 72.0F)
            .texOffs(192, 0)
            .addBox(-12.0F, -17.0F, 100.0F, 24.0F, 2.0F, 72.0F)
            .texOffs(0, 254)
            .addBox(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(76, 254)
            .addBox(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(368, 136)
            .addBox(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(0, 198)
            .addBox(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(330, 232)
            .addBox(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(352, 232)
            .addBox(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(374, 232)
            .addBox(14.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(388, 232)
            .addBox(-20.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(188, 232)
            .addBox(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .texOffs(0, 74)
            .addBox(-20.0F, -19.0F, 124.0F, 40.0F, 2.0F, 60.0F)
            .texOffs(200, 74)
            .addBox(-20.0F, -19.0F, 64.0F, 40.0F, 2.0F, 60.0F)
            .texOffs(0, 136)
            .addBox(-20.0F, -19.0F, 4.0F, 40.0F, 2.0F, 60.0F)
            .texOffs(200, 136)
            .addBox(-20.0F, -60.0F, 4.0F, 40.0F, 41.0F, 4.0F)
            .texOffs(288, 136)
            .addBox(20.0F, -56.0F, 21.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(298, 136)
            .addBox(-22.0F, -56.0F, 21.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(308, 136)
            .addBox(20.0F, -56.0F, 69.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(318, 136)
            .addBox(-22.0F, -56.0F, 69.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(328, 136)
            .addBox(20.0F, -56.0F, 117.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(338, 136)
            .addBox(-22.0F, -56.0F, 117.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(348, 136)
            .addBox(20.0F, -56.0F, 165.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(358, 136)
            .addBox(-22.0F, -56.0F, 165.0F, 2.0F, 37.0F, 3.0F)
            .texOffs(152, 254)
            .addBox(18.0F, -22.0F, 183.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(158, 254)
            .addBox(-20.0F, -22.0F, 183.0F, 2.0F, 3.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.addOrReplaceChild("wheel_0l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t0", CubeListBuilder.create().texOffs(204, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t1",
         CubeListBuilder.create().texOffs(232, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t2",
         CubeListBuilder.create().texOffs(260, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t3",
         CubeListBuilder.create().texOffs(288, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.addOrReplaceChild("wheel_0r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t0", CubeListBuilder.create().texOffs(316, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t1",
         CubeListBuilder.create().texOffs(344, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t2",
         CubeListBuilder.create().texOffs(372, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t3",
         CubeListBuilder.create().texOffs(400, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.addOrReplaceChild("wheel_1l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t0", CubeListBuilder.create().texOffs(428, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t1",
         CubeListBuilder.create().texOffs(456, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t2",
         CubeListBuilder.create().texOffs(484, 198).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t3",
         CubeListBuilder.create().texOffs(0, 232).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.addOrReplaceChild("wheel_1r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t0", CubeListBuilder.create().texOffs(28, 232).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t1",
         CubeListBuilder.create().texOffs(56, 232).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t2",
         CubeListBuilder.create().texOffs(84, 232).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t3",
         CubeListBuilder.create().texOffs(112, 232).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.addOrReplaceChild(
         "legs",
         CubeListBuilder.create()
            .texOffs(140, 232)
            .addBox(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(152, 232)
            .addBox(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(274, 232)
            .addBox(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(302, 232)
            .addBox(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(402, 232)
            .addBox(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 512, 288);
   }

   public void pose(float wheelRot, boolean legsDown) {
      for (ModelPart wheel : this.wheels) {
         wheel.xRot = wheelRot;
      }

      this.legs.visible = legsDown;
   }

   public void setupAnim(TrailerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
