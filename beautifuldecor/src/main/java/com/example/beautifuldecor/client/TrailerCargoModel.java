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

public class TrailerCargoModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_cargo"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerCargoModel(ModelPart root) {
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
            .texOffs(444, 407)
            .addBox(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .texOffs(360, 333)
            .addBox(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .texOffs(200, 229)
            .addBox(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 72.0F)
            .texOffs(0, 333)
            .addBox(-12.0F, -17.0F, 100.0F, 24.0F, 2.0F, 72.0F)
            .texOffs(268, 429)
            .addBox(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(344, 429)
            .addBox(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(192, 333)
            .addBox(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(276, 333)
            .addBox(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(142, 429)
            .addBox(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(164, 429)
            .addBox(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(186, 429)
            .addBox(14.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(200, 429)
            .addBox(-20.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(0, 429)
            .addBox(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .texOffs(0, 125)
            .addBox(-20.0F, -61.0F, 124.0F, 40.0F, 44.0F, 60.0F)
            .texOffs(200, 125)
            .addBox(-20.0F, -61.0F, 64.0F, 40.0F, 44.0F, 60.0F)
            .texOffs(0, 229)
            .addBox(-20.0F, -61.0F, 4.0F, 40.0F, 44.0F, 60.0F)
            .texOffs(0, 0)
            .addBox(20.0F, -17.0F, 30.0F, 1.0F, 5.0F, 120.0F)
            .texOffs(242, 0)
            .addBox(-21.0F, -17.0F, 30.0F, 1.0F, 5.0F, 120.0F)
            .texOffs(420, 429)
            .addBox(18.0F, -60.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(428, 429)
            .addBox(-20.0F, -60.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(436, 429)
            .addBox(-2.0F, -61.0F, 4.0F, 4.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.addOrReplaceChild("wheel_0l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t0", CubeListBuilder.create().texOffs(480, 333).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t1",
         CubeListBuilder.create().texOffs(0, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t2",
         CubeListBuilder.create().texOffs(28, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t3",
         CubeListBuilder.create().texOffs(56, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.addOrReplaceChild("wheel_0r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t0", CubeListBuilder.create().texOffs(84, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t1",
         CubeListBuilder.create().texOffs(112, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t2",
         CubeListBuilder.create().texOffs(140, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t3",
         CubeListBuilder.create().texOffs(168, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.addOrReplaceChild("wheel_1l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t0", CubeListBuilder.create().texOffs(196, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t1",
         CubeListBuilder.create().texOffs(224, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t2",
         CubeListBuilder.create().texOffs(252, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t3",
         CubeListBuilder.create().texOffs(280, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.addOrReplaceChild("wheel_1r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t0", CubeListBuilder.create().texOffs(308, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t1",
         CubeListBuilder.create().texOffs(336, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t2",
         CubeListBuilder.create().texOffs(364, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t3",
         CubeListBuilder.create().texOffs(392, 407).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.addOrReplaceChild(
         "legs",
         CubeListBuilder.create()
            .texOffs(420, 407)
            .addBox(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(432, 407)
            .addBox(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(86, 429)
            .addBox(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(114, 429)
            .addBox(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(214, 429)
            .addBox(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 512, 448);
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
