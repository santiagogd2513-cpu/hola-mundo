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

public class TrailerTankModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_tank"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerTankModel(ModelPart root) {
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
            .texOffs(280, 538)
            .addBox(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .texOffs(84, 504)
            .addBox(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 76.0F)
            .texOffs(200, 0)
            .addBox(-12.0F, -17.0F, 104.0F, 24.0F, 2.0F, 76.0F)
            .texOffs(0, 560)
            .addBox(-12.0F, -17.0F, 180.0F, 24.0F, 2.0F, 4.0F)
            .texOffs(138, 560)
            .addBox(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(214, 560)
            .addBox(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(384, 433)
            .addBox(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(0, 504)
            .addBox(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(446, 538)
            .addBox(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(468, 538)
            .addBox(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(56, 560)
            .addBox(8.0F, -22.0F, 189.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(70, 560)
            .addBox(-14.0F, -22.0F, 189.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(304, 538)
            .addBox(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .texOffs(360, 560)
            .addBox(-3.0F, -56.0F, 174.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(290, 560)
            .addBox(-3.0F, -56.0F, 118.0F, 6.0F, 1.0F, 3.0F)
            .texOffs(308, 560)
            .addBox(-3.0F, -56.0F, 62.0F, 6.0F, 1.0F, 3.0F)
            .texOffs(326, 560)
            .addBox(-3.0F, -56.0F, 6.0F, 6.0F, 1.0F, 3.0F)
            .texOffs(208, 538)
            .addBox(-5.0F, -58.0F, 90.0F, 10.0F, 3.0F, 10.0F)
            .texOffs(248, 538)
            .addBox(-4.0F, -59.0F, 91.0F, 8.0F, 1.0F, 8.0F)
            .texOffs(164, 538)
            .addBox(-8.0F, -27.0F, 184.0F, 16.0F, 10.0F, 6.0F)
            .texOffs(368, 433)
            .addBox(19.0F, -50.0F, 148.0F, 2.0F, 33.0F, 2.0F)
            .texOffs(376, 433)
            .addBox(-21.0F, -50.0F, 148.0F, 2.0F, 33.0F, 2.0F)
            .texOffs(344, 560)
            .addBox(18.0F, -38.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(352, 560)
            .addBox(-20.0F, -38.0F, 181.0F, 2.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.addOrReplaceChild("wheel_0l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t0", CubeListBuilder.create().texOffs(204, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t1",
         CubeListBuilder.create().texOffs(232, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t2",
         CubeListBuilder.create().texOffs(260, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t3",
         CubeListBuilder.create().texOffs(288, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.addOrReplaceChild("wheel_0r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t0", CubeListBuilder.create().texOffs(316, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t1",
         CubeListBuilder.create().texOffs(344, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t2",
         CubeListBuilder.create().texOffs(372, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t3",
         CubeListBuilder.create().texOffs(400, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.addOrReplaceChild("wheel_1l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t0", CubeListBuilder.create().texOffs(428, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t1",
         CubeListBuilder.create().texOffs(456, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t2",
         CubeListBuilder.create().texOffs(484, 504).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t3",
         CubeListBuilder.create().texOffs(0, 538).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.addOrReplaceChild("wheel_1r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t0", CubeListBuilder.create().texOffs(28, 538).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t1",
         CubeListBuilder.create().texOffs(56, 538).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t2",
         CubeListBuilder.create().texOffs(84, 538).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t3",
         CubeListBuilder.create().texOffs(112, 538).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.addOrReplaceChild(
         "legs",
         CubeListBuilder.create()
            .texOffs(140, 538)
            .addBox(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(152, 538)
            .addBox(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(390, 538)
            .addBox(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(418, 538)
            .addBox(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(84, 560)
            .addBox(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_tank_0_0 = p_body.addOrReplaceChild(
         "tank_0_0",
         CubeListBuilder.create().texOffs(0, 78).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offset(0.0F, -36.0F, 148.0F)
      );
      PartDefinition p_tank_0_1 = p_body.addOrReplaceChild(
         "tank_0_1",
         CubeListBuilder.create().texOffs(184, 78).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_0_2 = p_body.addOrReplaceChild(
         "tank_0_2",
         CubeListBuilder.create().texOffs(0, 149).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_0_3 = p_body.addOrReplaceChild(
         "tank_0_3",
         CubeListBuilder.create().texOffs(184, 149).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 2.356F)
      );
      PartDefinition p_tank_1_0 = p_body.addOrReplaceChild(
         "tank_1_0",
         CubeListBuilder.create().texOffs(0, 220).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offset(0.0F, -36.0F, 92.0F)
      );
      PartDefinition p_tank_1_1 = p_body.addOrReplaceChild(
         "tank_1_1",
         CubeListBuilder.create().texOffs(184, 220).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_1_2 = p_body.addOrReplaceChild(
         "tank_1_2",
         CubeListBuilder.create().texOffs(0, 291).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_1_3 = p_body.addOrReplaceChild(
         "tank_1_3",
         CubeListBuilder.create().texOffs(184, 291).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 2.356F)
      );
      PartDefinition p_tank_2_0 = p_body.addOrReplaceChild(
         "tank_2_0",
         CubeListBuilder.create().texOffs(0, 362).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offset(0.0F, -36.0F, 36.0F)
      );
      PartDefinition p_tank_2_1 = p_body.addOrReplaceChild(
         "tank_2_1",
         CubeListBuilder.create().texOffs(184, 362).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_2_2 = p_body.addOrReplaceChild(
         "tank_2_2",
         CubeListBuilder.create().texOffs(0, 433).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_2_3 = p_body.addOrReplaceChild(
         "tank_2_3",
         CubeListBuilder.create().texOffs(184, 433).addBox(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 2.356F)
      );
      return LayerDefinition.create(mesh, 512, 576);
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
