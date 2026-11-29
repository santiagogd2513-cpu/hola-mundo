package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.BulldozerEntity;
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

public class BulldozerModel extends EntityModel<BulldozerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "bulldozer"), "main");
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
   private final ModelPart police;
   private final ModelPart delivery;
   private final ModelPart construction;
   private final ModelPart fire;
   private final ModelPart bar;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart sirenBtn;
   private boolean barsOn;
   private final ModelPart blade;

   public BulldozerModel(ModelPart root) {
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
      this.police = this.body.getChild("police");
      this.delivery = this.body.getChild("delivery");
      this.construction = this.body.getChild("construction");
      this.fire = this.body.getChild("fire");
      this.bar = this.body.getChild("bar");
      this.barRed = this.body.getChild("bar_red");
      this.barBlue = this.body.getChild("bar_blue");
      this.sirenBtn = this.body.getChild("siren_btn");
      this.blade = this.body.getChild("blade");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 53)
            .addBox(9.0F, -2.0F, -24.0F, 8.0F, 2.0F, 46.0F)
            .texOffs(108, 53)
            .addBox(-17.0F, -2.0F, -24.0F, 8.0F, 2.0F, 46.0F)
            .texOffs(216, 53)
            .addBox(9.0F, -14.0F, -22.0F, 8.0F, 2.0F, 42.0F)
            .texOffs(0, 101)
            .addBox(-17.0F, -14.0F, -22.0F, 8.0F, 2.0F, 42.0F)
            .texOffs(32, 211)
            .addBox(10.0F, -6.0F, 8.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(52, 211)
            .addBox(-16.0F, -6.0F, 8.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(72, 211)
            .addBox(10.0F, -6.0F, -2.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(92, 211)
            .addBox(-16.0F, -6.0F, -2.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(112, 211)
            .addBox(10.0F, -6.0F, -12.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(132, 211)
            .addBox(-16.0F, -6.0F, -12.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(120, 0)
            .addBox(9.0F, -16.0F, -26.0F, 8.0F, 2.0F, 50.0F)
            .texOffs(236, 0)
            .addBox(-17.0F, -16.0F, -26.0F, 8.0F, 2.0F, 50.0F)
            .texOffs(0, 0)
            .addBox(-9.0F, -16.0F, -20.0F, 18.0F, 11.0F, 42.0F)
            .texOffs(56, 145)
            .addBox(-8.0F, -26.0F, -24.0F, 16.0F, 10.0F, 18.0F)
            .texOffs(328, 194)
            .addBox(-8.0F, -24.0F, -26.0F, 16.0F, 8.0F, 2.0F)
            .texOffs(234, 211)
            .addBox(-7.0F, -23.0F, -27.0F, 14.0F, 6.0F, 1.0F)
            .texOffs(72, 221)
            .addBox(5.0F, -25.0F, -27.0F, 3.0F, 3.0F, 1.0F)
            .texOffs(80, 221)
            .addBox(-8.0F, -25.0F, -27.0F, 3.0F, 3.0F, 1.0F)
            .texOffs(142, 194)
            .addBox(-9.0F, -26.0F, 16.0F, 18.0F, 10.0F, 6.0F)
            .texOffs(348, 211)
            .addBox(5.0F, -24.0F, 22.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(356, 211)
            .addBox(-8.0F, -24.0F, 22.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(104, 221)
            .addBox(-3.0F, -10.0F, 22.0F, 6.0F, 2.0F, 1.0F)
            .texOffs(234, 194)
            .addBox(-6.0F, -14.0F, 26.0F, 12.0F, 8.0F, 4.0F)
            .texOffs(268, 211)
            .addBox(-8.0F, -16.0F, 22.0F, 16.0F, 2.0F, 4.0F)
            .texOffs(226, 194)
            .addBox(5.0F, -38.0F, -18.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(308, 211)
            .addBox(4.0F, -40.0F, -19.0F, 4.0F, 2.0F, 4.0F)
            .texOffs(124, 145)
            .addBox(-9.0F, -18.0F, -6.0F, 18.0F, 2.0F, 24.0F)
            .texOffs(0, 211)
            .addBox(-4.0F, -20.0F, 2.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(206, 194)
            .addBox(-4.0F, -32.0F, 10.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(324, 211)
            .addBox(-2.0F, -36.0F, 10.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(288, 194)
            .addBox(-8.0F, -24.0F, -6.0F, 16.0F, 6.0F, 4.0F)
            .texOffs(266, 194)
            .addBox(-9.0F, -22.0F, 0.0F, 3.0F, 4.0F, 8.0F)
            .texOffs(88, 221)
            .addBox(-8.0F, -24.0F, 2.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(152, 211)
            .addBox(5.0F, -28.0F, 5.0F, 1.0F, 8.0F, 1.0F)
            .texOffs(264, 211)
            .addBox(3.0F, -26.0F, 5.0F, 1.0F, 6.0F, 1.0F)
            .texOffs(208, 145)
            .addBox(7.0F, -40.0F, -6.0F, 2.0F, 22.0F, 2.0F)
            .texOffs(216, 145)
            .addBox(7.0F, -40.0F, 18.0F, 2.0F, 22.0F, 2.0F)
            .texOffs(224, 145)
            .addBox(-9.0F, -40.0F, -6.0F, 2.0F, 22.0F, 2.0F)
            .texOffs(232, 145)
            .addBox(-9.0F, -40.0F, 18.0F, 2.0F, 22.0F, 2.0F)
            .texOffs(192, 101)
            .addBox(-10.0F, -42.0F, -8.0F, 20.0F, 2.0F, 28.0F)
            .texOffs(142, 221)
            .addBox(6.0F, -42.0F, -9.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(150, 221)
            .addBox(-9.0F, -42.0F, -9.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(158, 221)
            .addBox(1.0F, -26.0F, -3.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(164, 221)
            .addBox(-3.0F, -26.0F, -3.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(13.0F, -7.0F, 20.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(280, 145).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(306, 145).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(332, 145).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(358, 145).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.0F, -7.0F, -22.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(0, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(26, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(52, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(78, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-13.0F, -7.0F, 20.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(104, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(130, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(156, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(182, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.0F, -7.0F, -22.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(208, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(234, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(260, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(286, 175).addBox(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.addOrReplaceChild("police", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_delivery = p_body.addOrReplaceChild("delivery", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_construction = p_body.addOrReplaceChild("construction", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_fire = p_body.addOrReplaceChild("fire", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar = p_body.addOrReplaceChild("bar", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_red = p_body.addOrReplaceChild("bar_red", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_blue = p_body.addOrReplaceChild("bar_blue", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_siren_btn = p_body.addOrReplaceChild("siren_btn", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -24.0F, 0.0F, -0.698F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(118, 221)
            .addBox(-2.0F, -3.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(130, 221)
            .addBox(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(336, 211)
            .addBox(2.0F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F)
            .texOffs(342, 211)
            .addBox(-3.0F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F)
            .texOffs(96, 221)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_blade = p_body.addOrReplaceChild(
         "blade",
         CubeListBuilder.create()
            .texOffs(288, 101)
            .addBox(10.0F, -1.0F, -26.0F, 2.0F, 4.0F, 26.0F)
            .texOffs(0, 145)
            .addBox(-12.0F, -1.0F, -26.0F, 2.0F, 4.0F, 26.0F)
            .texOffs(0, 194)
            .addBox(-17.0F, -4.0F, -29.0F, 34.0F, 14.0F, 3.0F)
            .texOffs(0, 221)
            .addBox(-17.0F, 8.0F, -31.0F, 34.0F, 2.0F, 2.0F)
            .texOffs(156, 211)
            .addBox(-17.0F, -6.0F, -30.0F, 34.0F, 2.0F, 5.0F)
            .texOffs(240, 145)
            .addBox(15.0F, -4.0F, -26.0F, 2.0F, 14.0F, 8.0F)
            .texOffs(260, 145)
            .addBox(-17.0F, -4.0F, -26.0F, 2.0F, 14.0F, 8.0F)
            .texOffs(190, 194)
            .addBox(8.0F, -14.0F, -12.0F, 2.0F, 13.0F, 2.0F)
            .texOffs(198, 194)
            .addBox(-10.0F, -14.0F, -12.0F, 2.0F, 13.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -10.0F, -12.0F, -0.314F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(74, 194)
            .addBox(-8.0F, -38.0F, -6.0F, 16.0F, 16.0F, 1.0F)
            .texOffs(100, 101)
            .addBox(8.0F, -38.0F, -4.0F, 1.0F, 16.0F, 22.0F)
            .texOffs(146, 101)
            .addBox(-9.0F, -38.0F, -4.0F, 1.0F, 16.0F, 22.0F)
            .texOffs(108, 194)
            .addBox(-8.0F, -38.0F, 18.0F, 16.0F, 16.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 384, 384);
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

   public void setSkin(int skin) {
      this.police.visible = skin == 1;
      this.delivery.visible = skin == 2;
      this.construction.visible = skin == 3;
      this.fire.visible = skin == 4;
      this.barsOn = skin == 1 || skin == 4;
      this.bar.visible = this.barsOn;
      this.sirenBtn.visible = this.barsOn || skin == 5;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.visible = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.visible = this.barsOn && (phase == -2 || phase == 1);
   }

   public void setBlade(float down) {
      this.blade.xRot = -(1.0F - down) * 0.3142F;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(BulldozerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
