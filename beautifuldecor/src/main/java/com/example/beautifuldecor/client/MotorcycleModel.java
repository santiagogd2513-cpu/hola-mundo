package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.MotorcycleEntity;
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

public class MotorcycleModel extends EntityModel<MotorcycleEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "motorcycle"), "main");
   private final ModelPart root;
   private final ModelPart frontWheel;
   private final ModelPart rearWheel;
   private final ModelPart steer;
   private final ModelPart kickstand;
   private final ModelPart police;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart deliveryBox;

   public MotorcycleModel(ModelPart root) {
      this.root = root;
      ModelPart bike = root.getChild("bike");
      this.rearWheel = bike.getChild("rear_wheel");
      this.steer = bike.getChild("steer");
      this.frontWheel = this.steer.getChild("fork").getChild("front_wheel");
      this.kickstand = bike.getChild("kickstand");
      this.police = bike.getChild("police");
      this.barRed = this.police.getChild("bar_red");
      this.barBlue = this.police.getChild("bar_blue");
      this.deliveryBox = bike.getChild("delivery_box");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition bike = root.addOrReplaceChild(
         "bike",
         CubeListBuilder.create()
            .texOffs(218, 0)
            .addBox(-2.5F, -11.1F, -5.0F, 5.0F, 5.0F, 8.0F)
            .texOffs(128, 27)
            .addBox(-2.0F, -13.0F, -4.9F, 4.0F, 2.0F, 5.0F)
            .texOffs(102, 27)
            .addBox(2.5F, -10.6F, -2.5F, 1.0F, 4.0F, 4.0F)
            .texOffs(234, 27)
            .addBox(-3.5F, -10.6F, -3.0F, 1.0F, 4.0F, 3.0F)
            .texOffs(38, 35)
            .addBox(2.4F, -7.7F, 3.0F, 1.0F, 3.0F, 3.0F)
            .texOffs(28, 35)
            .addBox(-2.0F, -10.7F, -6.9F, 4.0F, 5.0F, 1.0F)
            .texOffs(64, 14)
            .addBox(-3.0F, -4.8F, -7.0F, 6.0F, 2.0F, 9.0F)
            .texOffs(86, 35)
            .addBox(-2.0F, -5.6F, -10.3F, 4.0F, 2.0F, 3.0F)
            .texOffs(30, 0)
            .addBox(3.1F, -10.9F, -10.0F, 1.0F, 5.0F, 9.0F)
            .texOffs(178, 35)
            .addBox(3.7F, -12.9F, -13.0F, 3.0F, 1.0F, 3.0F)
            .texOffs(202, 35)
            .addBox(6.4F, -12.9F, -13.0F, 1.0F, 1.0F, 3.0F)
            .texOffs(50, 0)
            .addBox(-4.1F, -10.9F, -10.0F, 1.0F, 5.0F, 9.0F)
            .texOffs(190, 35)
            .addBox(-6.7F, -12.9F, -13.0F, 3.0F, 1.0F, 3.0F)
            .texOffs(210, 35)
            .addBox(-7.4F, -12.9F, -13.0F, 1.0F, 1.0F, 3.0F)
            .texOffs(120, 42)
            .addBox(3.2F, -19.9F, -9.9F, 1.0F, 2.0F, 1.0F)
            .texOffs(66, 42)
            .addBox(3.4F, -21.3F, -9.3F, 3.0F, 2.0F, 1.0F)
            .texOffs(124, 42)
            .addBox(-4.2F, -19.9F, -9.9F, 1.0F, 2.0F, 1.0F)
            .texOffs(74, 42)
            .addBox(-6.4F, -21.3F, -9.3F, 3.0F, 2.0F, 1.0F)
            .texOffs(190, 0)
            .addBox(-2.5F, -16.5F, -7.1F, 5.0F, 4.0F, 9.0F)
            .texOffs(30, 27)
            .addBox(-1.5F, -17.5F, -6.5F, 3.0F, 1.0F, 7.0F)
            .texOffs(78, 27)
            .addBox(2.3F, -15.5F, -4.5F, 1.0F, 3.0F, 5.0F)
            .texOffs(90, 27)
            .addBox(-3.3F, -15.5F, -4.5F, 1.0F, 3.0F, 5.0F)
            .texOffs(124, 14)
            .addBox(-2.5F, -11.9F, -1.7F, 5.0F, 2.0F, 9.0F)
            .texOffs(164, 27)
            .addBox(-1.5F, -12.1F, 8.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(234, 35)
            .addBox(-0.5F, -11.2F, 12.6F, 1.0F, 2.0F, 2.0F)
            .texOffs(82, 42)
            .addBox(-1.5F, -10.4F, 14.3F, 3.0F, 2.0F, 1.0F)
            .texOffs(50, 27)
            .addBox(3.1F, -7.0F, 4.5F, 1.0F, 2.0F, 6.0F)
            .texOffs(46, 35)
            .addBox(3.1F, -6.9F, 0.3F, 1.0F, 3.0F, 3.0F)
            .texOffs(158, 42)
            .addBox(2.7F, -4.9F, 1.3F, 3.0F, 1.0F, 1.0F)
            .texOffs(64, 27)
            .addBox(-4.1F, -7.0F, 4.5F, 1.0F, 2.0F, 6.0F)
            .texOffs(54, 35)
            .addBox(-4.1F, -6.9F, 0.3F, 1.0F, 3.0F, 3.0F)
            .texOffs(166, 42)
            .addBox(-5.7F, -4.9F, 1.3F, 3.0F, 1.0F, 1.0F)
            .texOffs(242, 27)
            .addBox(-1.0F, -10.5F, 5.0F, 2.0F, 5.0F, 2.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_shell = bike.addOrReplaceChild(
         "shell",
         CubeListBuilder.create()
            .texOffs(94, 14)
            .addBox(-3.0F, -0.4F, -9.0F, 6.0F, 2.0F, 9.0F)
            .texOffs(0, 14)
            .addBox(3.0F, 0.6F, -9.0F, 1.0F, 4.0F, 9.0F)
            .texOffs(20, 14)
            .addBox(-4.0F, 0.6F, -9.0F, 1.0F, 4.0F, 9.0F)
            .texOffs(18, 42)
            .addBox(-3.0F, 2.4F, -9.5F, 6.0F, 1.0F, 2.0F)
            .texOffs(178, 14)
            .addBox(-3.0F, 4.1F, -9.0F, 6.0F, 1.0F, 9.0F)
            .texOffs(98, 42)
            .addBox(0.6F, 1.4F, -9.8F, 2.0F, 2.0F, 1.0F)
            .texOffs(104, 42)
            .addBox(-2.6F, 1.4F, -9.8F, 2.0F, 2.0F, 1.0F)
            .texOffs(116, 42)
            .addBox(-0.5F, 1.4F, -9.9F, 1.0F, 2.0F, 1.0F)
            .texOffs(208, 14)
            .addBox(-2.0F, 1.1F, -8.5F, 4.0F, 3.0F, 7.0F),
         PartPose.offsetAndRotation(0.0F, -18.0F, -8.6F, 0.262F, 0.0F, 0.0F)
      );
      PartDefinition p_windscreen = bike.addOrReplaceChild(
         "windscreen",
         CubeListBuilder.create().texOffs(16, 35).addBox(-2.5F, -4.9F, -0.5F, 5.0F, 5.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -18.4F, -9.8F, -0.593F, 0.0F, 0.0F)
      );
      PartDefinition p_tail = bike.addOrReplaceChild(
         "tail",
         CubeListBuilder.create()
            .texOffs(152, 14)
            .addBox(-2.5F, -2.9F, -1.0F, 5.0F, 3.0F, 8.0F)
            .texOffs(128, 42)
            .addBox(-2.0F, -2.1F, 7.0F, 4.0F, 1.0F, 1.0F)
            .texOffs(146, 27)
            .addBox(-1.5F, -0.1F, -0.5F, 3.0F, 1.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, -11.0F, 6.0F, 0.227F, 0.0F, 0.0F)
      );
      PartDefinition p_exhaust = bike.addOrReplaceChild(
         "exhaust",
         CubeListBuilder.create()
            .texOffs(40, 14)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 10.0F)
            .texOffs(110, 42)
            .addBox(-1.0F, -1.2F, 9.8F, 2.0F, 2.0F, 1.0F)
            .texOffs(134, 35)
            .addBox(-1.0F, 0.3F, -1.2F, 2.0F, 3.0F, 2.0F),
         PartPose.offsetAndRotation(-3.8F, -6.4F, 1.0F, 0.175F, 0.0F, 0.0F)
      );
      PartDefinition p_kickstand = bike.addOrReplaceChild(
         "kickstand",
         CubeListBuilder.create()
            .texOffs(62, 35)
            .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F)
            .texOffs(90, 42)
            .addBox(-1.0F, 4.8F, -1.0F, 2.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(3.6F, -5.0F, 1.0F, 0.0F, 0.0F, -0.349F)
      );
      PartDefinition p_police = bike.addOrReplaceChild(
         "police",
         CubeListBuilder.create()
            .texOffs(0, 42)
            .addBox(-3.5F, -15.5F, 8.5F, 7.0F, 1.0F, 2.0F)
            .texOffs(186, 42)
            .addBox(-0.5F, -18.5F, -1.0F, 1.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_police.addOrReplaceChild(
         "bar_red", CubeListBuilder.create().texOffs(46, 42).addBox(-3.25F, -16.5F, 8.5F, 3.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_police.addOrReplaceChild(
         "bar_blue", CubeListBuilder.create().texOffs(56, 42).addBox(0.25F, -16.5F, 8.5F, 3.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_delivery_box = bike.addOrReplaceChild(
         "delivery_box",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-4.0F, -21.5F, 8.5F, 8.0F, 7.0F, 7.0F)
            .texOffs(0, 27)
            .addBox(-4.0F, -22.4F, 8.5F, 8.0F, 1.0F, 7.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel = bike.addOrReplaceChild(
         "rear_wheel",
         CubeListBuilder.create().texOffs(148, 35).addBox(-3.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -5.5F, 10.0F, 0.4F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t0 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t0", CubeListBuilder.create().texOffs(70, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t1 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t1",
         CubeListBuilder.create().texOffs(86, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t2 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t2",
         CubeListBuilder.create().texOffs(102, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t3 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t3",
         CubeListBuilder.create().texOffs(118, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_d0 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_d0", CubeListBuilder.create().texOffs(210, 27).addBox(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_d1 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_d1",
         CubeListBuilder.create().texOffs(222, 27).addBox(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_steer = bike.addOrReplaceChild(
         "steer",
         CubeListBuilder.create()
            .texOffs(66, 35)
            .addBox(-3.5F, -0.6F, -1.7F, 7.0F, 2.0F, 3.0F)
            .texOffs(100, 35)
            .addBox(-2.0F, -2.4F, -0.3F, 4.0F, 2.0F, 3.0F)
            .texOffs(138, 42)
            .addBox(1.9F, 0.7F, -0.1F, 4.0F, 1.0F, 1.0F)
            .texOffs(174, 42)
            .addBox(5.4F, 0.9F, 0.1F, 2.0F, 1.0F, 1.0F)
            .texOffs(218, 35)
            .addBox(5.9F, 0.1F, -3.3F, 1.0F, 1.0F, 3.0F)
            .texOffs(148, 42)
            .addBox(-5.9F, 0.7F, -0.1F, 4.0F, 1.0F, 1.0F)
            .texOffs(180, 42)
            .addBox(-7.4F, 0.9F, 0.1F, 2.0F, 1.0F, 1.0F)
            .texOffs(226, 35)
            .addBox(-6.9F, 0.1F, -3.3F, 1.0F, 1.0F, 3.0F)
            .texOffs(190, 42)
            .addBox(2.5F, -0.3F, 0.4F, 1.0F, 1.0F, 1.0F)
            .texOffs(194, 42)
            .addBox(-3.5F, -0.3F, 0.4F, 1.0F, 1.0F, 1.0F)
            .texOffs(198, 42)
            .addBox(-0.5F, -3.1F, 0.7F, 1.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, -16.5F, -7.0F)
      );
      PartDefinition p_fork = p_steer.addOrReplaceChild(
         "fork",
         CubeListBuilder.create()
            .texOffs(112, 27)
            .addBox(2.3F, 1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(0, 35)
            .addBox(2.3F, 6.5F, -1.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(114, 35)
            .addBox(2.3F, 11.0F, -1.5F, 2.0F, 2.0F, 3.0F)
            .texOffs(120, 27)
            .addBox(-4.3F, 1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(8, 35)
            .addBox(-4.3F, 6.5F, -1.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(124, 35)
            .addBox(-4.3F, 11.0F, -1.5F, 2.0F, 2.0F, 3.0F)
            .texOffs(142, 35)
            .addBox(2.5F, 8.9F, 1.0F, 1.0F, 3.0F, 2.0F)
            .texOffs(230, 14)
            .addBox(-2.0F, 5.1F, -4.5F, 4.0F, 1.0F, 8.0F)
            .texOffs(34, 42)
            .addBox(-2.0F, 5.7F, -6.0F, 4.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.419F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel = p_fork.addOrReplaceChild(
         "front_wheel",
         CubeListBuilder.create().texOffs(164, 35).addBox(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.4F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t0 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t0",
         CubeListBuilder.create().texOffs(134, 0).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t1 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t1",
         CubeListBuilder.create().texOffs(148, 0).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t2 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t2",
         CubeListBuilder.create().texOffs(162, 0).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t3 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t3",
         CubeListBuilder.create().texOffs(176, 0).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_d0 = p_front_wheel.addOrReplaceChild(
         "front_wheel_d0",
         CubeListBuilder.create().texOffs(182, 27).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_d1 = p_front_wheel.addOrReplaceChild(
         "front_wheel_d1",
         CubeListBuilder.create().texOffs(196, 27).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 256, 256);
   }

   public void pose(float wheelRot, float steerRot, boolean parked) {
      this.frontWheel.xRot = wheelRot;
      this.rearWheel.xRot = wheelRot;
      this.steer.yRot = steerRot;
      this.kickstand.visible = parked;
   }

   public void setSkin(int skin) {
      this.police.visible = skin == 1;
      this.deliveryBox.visible = skin == 2;
      this.barRed.visible = true;
      this.barBlue.visible = true;
   }

   public void setBarPhase(int phase) {
      this.barRed.visible = phase == 0;
      this.barBlue.visible = phase == 1;
   }

   public void setupAnim(MotorcycleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
