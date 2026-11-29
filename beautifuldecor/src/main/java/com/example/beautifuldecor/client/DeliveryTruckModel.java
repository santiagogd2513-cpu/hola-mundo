package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DeliveryTruckEntity;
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

public class DeliveryTruckModel extends EntityModel<DeliveryTruckEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "delivery_truck"), "main");
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final ModelPart wheelFl;
   private final ModelPart wheelFr;
   private final ModelPart wheelRl;
   private final ModelPart wheelRr;
   private final ModelPart steerL;
   private final ModelPart steerR;
   private final ModelPart steeringWheel;

   public DeliveryTruckModel(ModelPart root) {
      this.root = root;
      this.body = root.getChild("body");
      this.glass = root.getChild("glass");
      this.steerL = this.body.getChild("steer_l");
      this.steerR = this.body.getChild("steer_r");
      this.wheelFl = this.steerL.getChild("wheel_fl");
      this.wheelFr = this.steerR.getChild("wheel_fr");
      this.wheelRl = this.body.getChild("wheel_rl");
      this.wheelRr = this.body.getChild("wheel_rr");
      this.steeringWheel = this.body.getChild("steering_tilt").getChild("steering_wheel");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(52, 98)
            .addBox(-9.0F, -11.0F, 36.0F, 18.0F, 3.0F, 30.0F)
            .texOffs(148, 98)
            .addBox(-9.0F, -11.0F, 6.0F, 18.0F, 3.0F, 30.0F)
            .texOffs(0, 136)
            .addBox(-9.0F, -11.0F, -24.0F, 18.0F, 3.0F, 30.0F)
            .texOffs(152, 217)
            .addBox(-10.0F, -11.0F, -27.0F, 20.0F, 5.0F, 13.0F)
            .texOffs(80, 217)
            .addBox(10.0F, -11.0F, 10.0F, 4.0F, 5.0F, 14.0F)
            .texOffs(116, 217)
            .addBox(-14.0F, -11.0F, 10.0F, 4.0F, 5.0F, 14.0F)
            .texOffs(238, 278)
            .addBox(12.0F, -9.0F, 47.0F, 2.0F, 6.0F, 1.0F)
            .texOffs(244, 278)
            .addBox(-14.0F, -9.0F, 47.0F, 2.0F, 6.0F, 1.0F)
            .texOffs(0, 0)
            .addBox(-15.0F, -43.0F, 4.0F, 30.0F, 34.0F, 64.0F)
            .texOffs(108, 278)
            .addBox(-15.0F, -12.0F, 68.0F, 30.0F, 4.0F, 3.0F)
            .texOffs(88, 278)
            .addBox(11.0F, -21.0F, 68.0F, 4.0F, 7.0F, 1.0F)
            .texOffs(98, 278)
            .addBox(-15.0F, -21.0F, 68.0F, 4.0F, 7.0F, 1.0F)
            .texOffs(82, 293)
            .addBox(12.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(88, 293)
            .addBox(-14.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(94, 293)
            .addBox(-1.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(0, 169)
            .addBox(-14.0F, -12.0F, -24.0F, 28.0F, 2.0F, 26.0F)
            .texOffs(188, 0)
            .addBox(12.0F, -25.0F, -22.0F, 2.0F, 14.0F, 24.0F)
            .texOffs(0, 98)
            .addBox(-14.0F, -25.0F, -22.0F, 2.0F, 14.0F, 24.0F)
            .texOffs(64, 237)
            .addBox(14.0F, -10.0F, -20.0F, 3.0F, 1.0F, 16.0F)
            .texOffs(102, 237)
            .addBox(-17.0F, -10.0F, -20.0F, 3.0F, 1.0F, 16.0F)
            .texOffs(16, 287)
            .addBox(14.0F, -22.0F, -20.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(28, 287)
            .addBox(-15.0F, -22.0F, -20.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(184, 169)
            .addBox(-14.0F, -34.0F, 0.0F, 28.0F, 22.0F, 2.0F)
            .texOffs(140, 237)
            .addBox(-12.0F, -23.0F, -22.0F, 24.0F, 11.0F, 5.0F)
            .texOffs(198, 237)
            .addBox(-2.0F, -16.0F, -14.0F, 4.0F, 4.0F, 11.0F)
            .texOffs(64, 287)
            .addBox(-1.0F, -20.0F, -12.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(76, 268)
            .addBox(3.0F, -14.0F, -13.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(0, 255)
            .addBox(3.0F, -25.0F, -5.0F, 8.0F, 11.0F, 2.0F)
            .texOffs(40, 287)
            .addBox(5.0F, -29.0F, -5.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(108, 268)
            .addBox(-11.0F, -14.0F, -13.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(20, 255)
            .addBox(-11.0F, -25.0F, -5.0F, 8.0F, 11.0F, 2.0F)
            .texOffs(52, 287)
            .addBox(-9.0F, -29.0F, -5.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(226, 278)
            .addBox(6.0F, -18.0F, -20.0F, 2.0F, 3.0F, 4.0F)
            .texOffs(38, 293)
            .addBox(1.0F, -21.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(44, 293)
            .addBox(-3.0F, -21.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(0, 237)
            .addBox(-14.0F, -25.0F, -26.0F, 28.0F, 14.0F, 4.0F)
            .texOffs(42, 268)
            .addBox(-8.0F, -22.0F, -27.0F, 16.0F, 9.0F, 1.0F)
            .texOffs(64, 278)
            .addBox(9.0F, -21.0F, -27.0F, 5.0F, 7.0F, 1.0F)
            .texOffs(76, 278)
            .addBox(-14.0F, -21.0F, -27.0F, 5.0F, 7.0F, 1.0F)
            .texOffs(152, 268)
            .addBox(-15.0F, -13.0F, -30.0F, 30.0F, 5.0F, 4.0F)
            .texOffs(174, 278)
            .addBox(-11.0F, -8.0F, -28.0F, 22.0F, 3.0F, 4.0F)
            .texOffs(22, 293)
            .addBox(5.0F, -11.0F, -31.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(30, 293)
            .addBox(-8.0F, -11.0F, -31.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(144, 287)
            .addBox(-4.0F, -12.0F, -31.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(104, 136)
            .addBox(-14.0F, -36.0F, -26.0F, 28.0F, 2.0F, 28.0F)
            .texOffs(40, 255)
            .addBox(12.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(52, 255)
            .addBox(-14.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(64, 255)
            .addBox(12.0F, -34.0F, -2.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(76, 255)
            .addBox(-14.0F, -34.0F, -2.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(88, 255)
            .addBox(10.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(100, 255)
            .addBox(-12.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .texOffs(66, 293)
            .addBox(14.0F, -29.0F, -21.0F, 3.0F, 1.0F, 1.0F)
            .texOffs(74, 293)
            .addBox(-17.0F, -29.0F, -21.0F, 3.0F, 1.0F, 1.0F)
            .texOffs(228, 237)
            .addBox(17.0F, -32.0F, -22.0F, 2.0F, 10.0F, 4.0F)
            .texOffs(240, 237)
            .addBox(-19.0F, -32.0F, -22.0F, 2.0F, 10.0F, 4.0F)
            .texOffs(112, 255)
            .addBox(-13.0F, -38.0F, -6.0F, 26.0F, 2.0F, 10.0F)
            .texOffs(0, 278)
            .addBox(-13.0F, -41.0F, -2.0F, 26.0F, 3.0F, 6.0F)
            .texOffs(72, 287)
            .addBox(-13.0F, -43.0F, 1.0F, 26.0F, 2.0F, 3.0F)
            .texOffs(96, 136)
            .addBox(-14.0F, -42.0F, 2.0F, 2.0F, 30.0F, 2.0F)
            .texOffs(0, 287)
            .addBox(-15.0F, -44.0F, 1.0F, 4.0F, 2.0F, 4.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offsetAndRotation(13.0F, -7.5F, 36.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(0, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(20, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(40, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(60, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.0F, -7.5F, -17.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(80, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(100, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(120, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(140, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offsetAndRotation(-13.0F, -7.5F, 36.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(160, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(180, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(200, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(220, 197).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.0F, -7.5F, -17.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(0, 217).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(20, 217).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(40, 217).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(60, 217).addBox(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(7.0F, -20.5F, -14.5F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(218, 287)
            .addBox(-4.0F, -5.0F, -1.0F, 9.0F, 1.0F, 2.0F)
            .texOffs(0, 293)
            .addBox(-4.0F, 4.0F, -1.0F, 9.0F, 1.0F, 2.0F)
            .texOffs(140, 268)
            .addBox(4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(146, 268)
            .addBox(-4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(130, 287)
            .addBox(-2.0F, -2.0F, -1.0F, 5.0F, 3.0F, 2.0F)
            .texOffs(50, 293)
            .addBox(-3.0F, -1.0F, -1.0F, 7.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(184, 255)
            .addBox(12.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(192, 255)
            .addBox(-14.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(162, 287)
            .addBox(-13.0F, -10.0F, -1.0F, 26.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -25.0F, -24.0F, -0.209F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(108, 169)
            .addBox(13.0F, -34.0F, -20.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(146, 169)
            .addBox(-14.0F, -34.0F, -20.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(0, 268)
            .addBox(-10.0F, -33.0F, 1.0F, 20.0F, 9.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(200, 255).addBox(-12.0F, -9.0F, -0.5F, 24.0F, 9.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -25.0F, -24.0F, -0.209F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 256, 320);
   }

   public void pose(float wheelRot, float steerRot) {
      this.wheelFl.xRot = wheelRot;
      this.wheelFr.xRot = wheelRot;
      this.wheelRl.xRot = wheelRot;
      this.wheelRr.xRot = wheelRot;
      this.steerL.yRot = steerRot;
      this.steerR.yRot = steerRot;
      this.steeringWheel.zRot = -steerRot * 2.5F;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(DeliveryTruckEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
