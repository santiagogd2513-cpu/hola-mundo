package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SupercarEntity;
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

public class SupercarModel extends EntityModel<SupercarEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "bugotti_chillon"), "main");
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
   private final ModelPart racing;
   private final ModelPart cop;
   private final ModelPart street;
   private final ModelPart taxi;
   private final ModelPart bar;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart sirenBtn;
   private boolean barsOn;

   public SupercarModel(ModelPart root) {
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
      this.racing = this.body.getChild("racing");
      this.cop = this.body.getChild("cop");
      this.street = this.body.getChild("street");
      this.taxi = this.body.getChild("taxi");
      this.bar = this.body.getChild("bar");
      this.barRed = this.body.getChild("bar_red");
      this.barBlue = this.body.getChild("bar_blue");
      this.sirenBtn = this.body.getChild("siren_btn");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-9.0F, -5.0F, -31.0F, 18.0F, 2.0F, 64.0F)
            .texOffs(164, 0)
            .addBox(-14.0F, -5.0F, -16.0F, 28.0F, 2.0F, 32.0F)
            .texOffs(0, 207)
            .addBox(-15.0F, -4.0F, -38.0F, 30.0F, 2.0F, 7.0F)
            .texOffs(172, 196)
            .addBox(-12.0F, -8.0F, 32.0F, 24.0F, 5.0F, 5.0F)
            .texOffs(284, 0)
            .addBox(14.0F, -6.0F, -16.0F, 2.0F, 2.0F, 32.0F)
            .texOffs(0, 66)
            .addBox(-16.0F, -6.0F, -16.0F, 2.0F, 2.0F, 32.0F)
            .texOffs(204, 100)
            .addBox(8.0F, -15.0F, -29.0F, 2.0F, 11.0F, 13.0F)
            .texOffs(234, 100)
            .addBox(-10.0F, -15.0F, -29.0F, 2.0F, 11.0F, 13.0F)
            .texOffs(144, 100)
            .addBox(7.0F, -17.0F, 16.0F, 2.0F, 13.0F, 13.0F)
            .texOffs(174, 100)
            .addBox(-9.0F, -17.0F, 16.0F, 2.0F, 13.0F, 13.0F)
            .texOffs(166, 151)
            .addBox(-14.0F, -11.0F, -36.0F, 28.0F, 7.0F, 8.0F)
            .texOffs(0, 216)
            .addBox(-12.0F, -8.0F, -38.0F, 24.0F, 4.0F, 2.0F)
            .texOffs(284, 168)
            .addBox(-13.0F, -13.0F, -18.0F, 26.0F, 3.0F, 10.0F)
            .texOffs(16, 183)
            .addBox(-13.0F, -12.0F, -28.0F, 26.0F, 2.0F, 10.0F)
            .texOffs(284, 130)
            .addBox(11.0F, -15.0F, -29.0F, 5.0F, 4.0F, 13.0F)
            .texOffs(320, 130)
            .addBox(-16.0F, -15.0F, -29.0F, 5.0F, 4.0F, 13.0F)
            .texOffs(168, 183)
            .addBox(14.0F, -11.0F, -34.0F, 2.0F, 6.0F, 6.0F)
            .texOffs(184, 183)
            .addBox(-16.0F, -11.0F, -34.0F, 2.0F, 6.0F, 6.0F)
            .texOffs(146, 222)
            .addBox(-12.0F, -10.0F, -37.0F, 24.0F, 2.0F, 1.0F)
            .texOffs(262, 216)
            .addBox(12.0F, -10.0F, -37.0F, 2.0F, 4.0F, 1.0F)
            .texOffs(268, 216)
            .addBox(-14.0F, -10.0F, -37.0F, 2.0F, 4.0F, 1.0F)
            .texOffs(120, 216)
            .addBox(-9.0F, -8.0F, -39.0F, 18.0F, 4.0F, 1.0F)
            .texOffs(42, 222)
            .addBox(9.0F, -7.0F, -38.0F, 4.0F, 3.0F, 1.0F)
            .texOffs(52, 222)
            .addBox(-13.0F, -7.0F, -38.0F, 4.0F, 3.0F, 1.0F)
            .texOffs(300, 66)
            .addBox(14.0F, -15.0F, -11.0F, 2.0F, 9.0F, 21.0F)
            .texOffs(0, 100)
            .addBox(-16.0F, -15.0F, -11.0F, 2.0F, 9.0F, 21.0F)
            .texOffs(200, 183)
            .addBox(14.0F, -13.0F, -16.0F, 2.0F, 7.0F, 5.0F)
            .texOffs(214, 183)
            .addBox(-16.0F, -13.0F, -16.0F, 2.0F, 7.0F, 5.0F)
            .texOffs(356, 168)
            .addBox(14.0F, -13.0F, 10.0F, 2.0F, 7.0F, 6.0F)
            .texOffs(0, 183)
            .addBox(-16.0F, -13.0F, 10.0F, 2.0F, 7.0F, 6.0F)
            .texOffs(0, 130)
            .addBox(12.0F, -15.0F, -8.0F, 4.0F, 1.0F, 20.0F)
            .texOffs(48, 130)
            .addBox(-16.0F, -15.0F, -8.0F, 4.0F, 1.0F, 20.0F)
            .texOffs(286, 196)
            .addBox(16.0F, -13.0F, 10.0F, 1.0F, 5.0F, 5.0F)
            .texOffs(298, 196)
            .addBox(-17.0F, -13.0F, 10.0F, 1.0F, 5.0F, 5.0F)
            .texOffs(52, 216)
            .addBox(16.0F, -12.0F, -1.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(64, 216)
            .addBox(-17.0F, -12.0F, -1.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(334, 222)
            .addBox(16.0F, -16.0F, -5.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(342, 222)
            .addBox(-18.0F, -16.0F, -5.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(276, 207)
            .addBox(17.0F, -18.0F, -6.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(290, 207)
            .addBox(-20.0F, -18.0F, -6.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(264, 100)
            .addBox(-12.0F, -5.0F, -8.0F, 24.0F, 1.0F, 22.0F)
            .texOffs(204, 66)
            .addBox(12.0F, -14.0F, -8.0F, 2.0F, 9.0F, 22.0F)
            .texOffs(252, 66)
            .addBox(-14.0F, -14.0F, -8.0F, 2.0F, 9.0F, 22.0F)
            .texOffs(228, 130)
            .addBox(-13.0F, -20.0F, 12.0F, 26.0F, 15.0F, 2.0F)
            .texOffs(154, 207)
            .addBox(-12.0F, -11.0F, -8.0F, 24.0F, 4.0F, 4.0F)
            .texOffs(0, 151)
            .addBox(-2.0F, -9.0F, -4.0F, 4.0F, 4.0F, 13.0F)
            .texOffs(74, 207)
            .addBox(2.5F, -6.0F, 1.0F, 8.0F, 1.0F, 8.0F)
            .texOffs(100, 196)
            .addBox(2.5F, -15.0F, 9.0F, 8.0F, 9.0F, 2.0F)
            .texOffs(76, 216)
            .addBox(4.5F, -19.0F, 9.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(140, 196)
            .addBox(1.5F, -10.0F, 2.0F, 1.0F, 4.0F, 7.0F)
            .texOffs(106, 207)
            .addBox(-10.5F, -6.0F, 1.0F, 8.0F, 1.0F, 8.0F)
            .texOffs(120, 196)
            .addBox(-10.5F, -15.0F, 9.0F, 8.0F, 9.0F, 2.0F)
            .texOffs(88, 216)
            .addBox(-8.5F, -19.0F, 9.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(156, 196)
            .addBox(-2.5F, -10.0F, 2.0F, 1.0F, 4.0F, 7.0F)
            .texOffs(78, 222)
            .addBox(5.0F, -8.0F, -4.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(274, 216)
            .addBox(8.0F, -9.0F, -4.0F, 1.0F, 4.0F, 1.0F)
            .texOffs(222, 216)
            .addBox(10.0F, -7.0F, -5.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(158, 216)
            .addBox(2.0F, -13.0F, -7.0F, 9.0F, 2.0F, 3.0F)
            .texOffs(72, 196)
            .addBox(-2.0F, -10.0F, -1.0F, 4.0F, 1.0F, 10.0F)
            .texOffs(206, 216)
            .addBox(-2.0F, -11.0F, 0.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(62, 222)
            .addBox(-1.0F, -13.0F, 1.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(350, 222)
            .addBox(-1.0F, -14.0F, 1.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(232, 216)
            .addBox(-2.0F, -11.0F, 5.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(84, 222)
            .addBox(10.0F, -14.0F, -2.0F, 1.0F, 3.0F, 1.0F)
            .texOffs(88, 222)
            .addBox(2.0F, -14.0F, -2.0F, 1.0F, 3.0F, 1.0F)
            .texOffs(132, 183)
            .addBox(10.5F, -10.0F, 1.0F, 1.0F, 4.0F, 8.0F)
            .texOffs(310, 196)
            .addBox(10.5F, -14.0F, 7.0F, 1.0F, 6.0F, 4.0F)
            .texOffs(270, 222)
            .addBox(2.5F, -7.0F, 0.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(0, 226)
            .addBox(1.5F, -8.0F, 5.0F, 1.0F, 2.0F, 1.0F)
            .texOffs(150, 183)
            .addBox(-11.5F, -10.0F, 1.0F, 1.0F, 4.0F, 8.0F)
            .texOffs(320, 196)
            .addBox(-11.5F, -14.0F, 7.0F, 1.0F, 6.0F, 4.0F)
            .texOffs(288, 222)
            .addBox(-10.5F, -7.0F, 0.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(4, 226)
            .addBox(-2.5F, -8.0F, 5.0F, 1.0F, 2.0F, 1.0F)
            .texOffs(88, 183)
            .addBox(11.0F, -11.0F, -3.0F, 1.0F, 2.0F, 10.0F)
            .texOffs(110, 183)
            .addBox(-12.0F, -11.0F, -3.0F, 1.0F, 2.0F, 10.0F)
            .texOffs(100, 216)
            .addBox(11.0F, -13.0F, -2.0F, 1.0F, 2.0F, 4.0F)
            .texOffs(110, 216)
            .addBox(-12.0F, -13.0F, -2.0F, 1.0F, 2.0F, 4.0F)
            .texOffs(138, 207)
            .addBox(7.0F, -21.0F, 11.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(146, 207)
            .addBox(-9.0F, -21.0F, 11.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(286, 216)
            .addBox(-9.0F, -21.0F, 11.0F, 18.0F, 2.0F, 2.0F)
            .texOffs(366, 216)
            .addBox(-3.0F, -19.0F, 1.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(358, 222)
            .addBox(-1.0F, -21.0F, 2.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(252, 216)
            .addBox(5.5F, -10.0F, -6.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(364, 222)
            .addBox(1.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(370, 222)
            .addBox(-3.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(0, 196)
            .addBox(-13.0F, -22.0F, 2.0F, 26.0F, 1.0F, 10.0F)
            .texOffs(210, 207)
            .addBox(-3.0F, -25.0F, 5.0F, 6.0F, 3.0F, 5.0F)
            .texOffs(0, 222)
            .addBox(-3.0F, -25.0F, 4.0F, 6.0F, 3.0F, 1.0F)
            .texOffs(232, 207)
            .addBox(12.0F, -21.0F, 10.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(240, 207)
            .addBox(-14.0F, -21.0F, 10.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(96, 130)
            .addBox(11.0F, -18.0F, 15.0F, 5.0F, 7.0F, 14.0F)
            .texOffs(134, 130)
            .addBox(-16.0F, -18.0F, 15.0F, 5.0F, 7.0F, 14.0F)
            .texOffs(248, 168)
            .addBox(14.0F, -14.0F, 29.0F, 2.0F, 8.0F, 7.0F)
            .texOffs(266, 168)
            .addBox(-16.0F, -14.0F, 29.0F, 2.0F, 8.0F, 7.0F)
            .texOffs(34, 151)
            .addBox(-14.0F, -14.0F, 28.0F, 28.0F, 8.0F, 8.0F)
            .texOffs(92, 222)
            .addBox(-13.0F, -12.0F, 36.0F, 26.0F, 2.0F, 1.0F)
            .texOffs(304, 207)
            .addBox(4.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(318, 207)
            .addBox(-7.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(332, 207)
            .addBox(8.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(346, 207)
            .addBox(-11.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .texOffs(248, 207)
            .addBox(8.0F, -20.0F, 32.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(256, 207)
            .addBox(-10.0F, -20.0F, 32.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(240, 183)
            .addBox(-16.0F, -22.0F, 29.0F, 32.0F, 2.0F, 9.0F)
            .texOffs(106, 151)
            .addBox(15.0F, -24.0F, 28.0F, 1.0F, 6.0F, 10.0F)
            .texOffs(128, 151)
            .addBox(-16.0F, -24.0F, 28.0F, 1.0F, 6.0F, 10.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(12.5F, -5.5F, 22.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(284, 151).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(306, 151).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(328, 151).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(350, 151).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.0F, -5.5F, -22.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(88, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(108, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(128, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(148, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-12.5F, -5.5F, 22.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(0, 168).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(22, 168).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(44, 168).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(66, 168).addBox(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.0F, -5.5F, -22.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(168, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(188, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(208, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(228, 168).addBox(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_belt_l = p_body.addOrReplaceChild(
         "belt_l",
         CubeListBuilder.create().texOffs(228, 183).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 11.0F, 1.0F),
         PartPose.offsetAndRotation(9.5F, -17.5F, 8.5F, 0.0F, 0.0F, 0.559F)
      );
      PartDefinition p_belt_r = p_body.addOrReplaceChild(
         "belt_r",
         CubeListBuilder.create().texOffs(234, 183).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 11.0F, 1.0F),
         PartPose.offsetAndRotation(-9.5F, -17.5F, 8.5F, 0.0F, 0.0F, -0.559F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(6.5F, -11.5F, -3.0F, -0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(306, 222)
            .addBox(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(322, 222)
            .addBox(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(264, 207)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(270, 207)
            .addBox(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(242, 216)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(104, 226)
            .addBox(-3.0F, -1.0F, -1.0F, 7.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(150, 151)
            .addBox(11.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .texOffs(158, 151)
            .addBox(-13.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -13.0F, -8.0F, -0.942F, 0.0F, 0.0F)
      );
      PartDefinition p_deck = p_body.addOrReplaceChild(
         "deck",
         CubeListBuilder.create()
            .texOffs(46, 100)
            .addBox(-12.0F, -1.0F, 0.0F, 24.0F, 2.0F, 25.0F)
            .texOffs(230, 196)
            .addBox(4.0F, -2.0F, 4.5F, 5.0F, 1.0F, 9.0F)
            .texOffs(258, 196)
            .addBox(-9.0F, -2.0F, 4.5F, 5.0F, 1.0F, 9.0F),
         PartPose.offsetAndRotation(0.0F, -20.0F, 12.0F, -0.262F, 0.0F, 0.0F)
      );
      PartDefinition p_siren_btn = p_body.addOrReplaceChild(
         "siren_btn", CubeListBuilder.create().texOffs(376, 222).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar = p_body.addOrReplaceChild(
         "bar",
         CubeListBuilder.create()
            .texOffs(196, 222)
            .addBox(-9.0F, -23.0F, 2.0F, 18.0F, 1.0F, 2.0F)
            .texOffs(70, 222)
            .addBox(-1.0F, -25.0F, 2.0F, 2.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_body.addOrReplaceChild(
         "bar_red", CubeListBuilder.create().texOffs(326, 216).addBox(1.0F, -25.0F, 2.0F, 8.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_body.addOrReplaceChild(
         "bar_blue", CubeListBuilder.create().texOffs(346, 216).addBox(-9.0F, -25.0F, 2.0F, 8.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_racing = p_body.addOrReplaceChild(
         "racing",
         CubeListBuilder.create()
            .texOffs(14, 222)
            .addBox(13.0F, -6.0F, -38.0F, 4.0F, 1.0F, 3.0F)
            .texOffs(28, 222)
            .addBox(-17.0F, -6.0F, -38.0F, 4.0F, 1.0F, 3.0F)
            .texOffs(8, 226)
            .addBox(-13.0F, -15.0F, 37.0F, 26.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_cop = p_body.addOrReplaceChild(
         "cop",
         CubeListBuilder.create()
            .texOffs(236, 222)
            .addBox(-8.0F, -6.0F, -40.0F, 16.0F, 2.0F, 1.0F)
            .texOffs(278, 216)
            .addBox(7.0F, -8.0F, -39.0F, 1.0F, 4.0F, 1.0F)
            .texOffs(282, 216)
            .addBox(-8.0F, -8.0F, -39.0F, 1.0F, 4.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_street = p_body.addOrReplaceChild(
         "street",
         CubeListBuilder.create()
            .texOffs(68, 66)
            .addBox(14.0F, -4.0F, -16.0F, 2.0F, 1.0F, 32.0F)
            .texOffs(136, 66)
            .addBox(-16.0F, -4.0F, -16.0F, 2.0F, 1.0F, 32.0F)
            .texOffs(62, 226)
            .addBox(-10.0F, -3.0F, -39.0F, 20.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_taxi = p_body.addOrReplaceChild(
         "taxi", CubeListBuilder.create().texOffs(182, 216).addBox(-5.0F, -25.0F, 2.0F, 10.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(172, 130)
            .addBox(13.0F, -21.0F, -3.0F, 1.0F, 6.0F, 13.0F)
            .texOffs(200, 130)
            .addBox(-14.0F, -21.0F, -3.0F, 1.0F, 6.0F, 13.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(238, 151).addBox(-11.0F, -14.0F, -0.5F, 22.0F, 14.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -13.0F, -8.0F, -0.942F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 384, 320);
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
      this.racing.visible = skin == 1;
      this.cop.visible = skin == 2;
      this.street.visible = skin == 3;
      this.taxi.visible = skin == 4;
      this.barsOn = skin == 2;
      this.bar.visible = this.barsOn;
      this.sirenBtn.visible = this.barsOn;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.visible = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.visible = this.barsOn && (phase == -2 || phase == 1);
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(SupercarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
