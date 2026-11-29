package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.FurdTransitoEntity;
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

public class FurdTransitoModel extends EntityModel<FurdTransitoEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "furd_transito"), "main");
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

   public FurdTransitoModel(ModelPart root) {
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
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-14.0F, -5.0F, -42.0F, 28.0F, 2.0F, 84.0F)
            .texOffs(308, 188)
            .addBox(8.0F, -20.0F, -34.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(340, 188)
            .addBox(-10.0F, -20.0F, -34.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(0, 218)
            .addBox(8.0F, -20.0F, 19.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(32, 218)
            .addBox(-10.0F, -20.0F, 19.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(0, 247)
            .addBox(-13.0F, -20.0F, -42.0F, 26.0F, 12.0F, 6.0F)
            .texOffs(300, 218)
            .addBox(-13.0F, -23.0F, -42.0F, 26.0F, 3.0F, 16.0F)
            .texOffs(0, 294)
            .addBox(-13.0F, -23.0F, -26.0F, 26.0F, 3.0F, 4.0F)
            .texOffs(232, 148)
            .addBox(13.0F, -23.0F, -42.0F, 3.0F, 11.0F, 22.0F)
            .texOffs(282, 148)
            .addBox(-16.0F, -23.0F, -42.0F, 3.0F, 11.0F, 22.0F)
            .texOffs(66, 282)
            .addBox(13.0F, -12.0F, -42.0F, 3.0F, 4.0F, 8.0F)
            .texOffs(88, 282)
            .addBox(-16.0F, -12.0F, -42.0F, 3.0F, 4.0F, 8.0F)
            .texOffs(110, 282)
            .addBox(-16.0F, -8.0F, -43.0F, 32.0F, 4.0F, 7.0F)
            .texOffs(60, 294)
            .addBox(-8.0F, -18.0F, -43.0F, 16.0F, 6.0F, 1.0F)
            .texOffs(178, 294)
            .addBox(9.0F, -20.0F, -43.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(188, 294)
            .addBox(-13.0F, -20.0F, -43.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(292, 294)
            .addBox(-4.0F, -6.0F, -44.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(0, 188)
            .addBox(14.0F, -18.0F, -20.0F, 2.0F, 12.0F, 18.0F)
            .texOffs(40, 188)
            .addBox(-16.0F, -18.0F, -20.0F, 2.0F, 12.0F, 18.0F)
            .texOffs(64, 218)
            .addBox(14.0F, -31.0F, -2.0F, 2.0F, 25.0F, 3.0F)
            .texOffs(74, 218)
            .addBox(-16.0F, -31.0F, -2.0F, 2.0F, 25.0F, 3.0F)
            .texOffs(80, 188)
            .addBox(14.0F, -18.0F, 1.0F, 2.0F, 12.0F, 18.0F)
            .texOffs(120, 188)
            .addBox(-16.0F, -18.0F, 1.0F, 2.0F, 12.0F, 18.0F)
            .texOffs(332, 148)
            .addBox(14.0F, -31.0F, 34.0F, 2.0F, 25.0F, 8.0F)
            .texOffs(352, 148)
            .addBox(-16.0F, -31.0F, 34.0F, 2.0F, 25.0F, 8.0F)
            .texOffs(164, 148)
            .addBox(14.0F, -31.0F, 19.0F, 2.0F, 19.0F, 15.0F)
            .texOffs(198, 148)
            .addBox(-16.0F, -31.0F, 19.0F, 2.0F, 19.0F, 15.0F)
            .texOffs(0, 148)
            .addBox(14.0F, -31.0F, -20.0F, 2.0F, 1.0F, 39.0F)
            .texOffs(82, 148)
            .addBox(-16.0F, -31.0F, -20.0F, 2.0F, 1.0F, 39.0F)
            .texOffs(208, 294)
            .addBox(16.0F, -14.0F, -7.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(218, 294)
            .addBox(-17.0F, -14.0F, -7.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(118, 294)
            .addBox(16.0F, -14.0F, 12.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(130, 294)
            .addBox(-17.0F, -14.0F, 12.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(320, 282)
            .addBox(16.0F, -25.0F, -17.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(328, 282)
            .addBox(-18.0F, -25.0F, -17.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(326, 294)
            .addBox(14.0F, -24.0F, -17.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(334, 294)
            .addBox(-16.0F, -24.0F, -17.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(0, 86)
            .addBox(-16.0F, -32.0F, -19.0F, 32.0F, 1.0F, 61.0F)
            .texOffs(84, 218)
            .addBox(-14.0F, -31.0F, 40.0F, 28.0F, 25.0F, 2.0F)
            .texOffs(76, 265)
            .addBox(13.0F, -26.0F, 42.0F, 3.0F, 14.0F, 1.0F)
            .texOffs(84, 265)
            .addBox(-16.0F, -26.0F, 42.0F, 3.0F, 14.0F, 1.0F)
            .texOffs(238, 294)
            .addBox(-4.0F, -11.0F, 42.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(252, 282)
            .addBox(-15.0F, -9.0F, 41.0F, 30.0F, 5.0F, 4.0F)
            .texOffs(144, 218)
            .addBox(-14.0F, -31.0F, 20.0F, 28.0F, 25.0F, 2.0F)
            .texOffs(186, 86)
            .addBox(-14.0F, -6.0F, -26.0F, 28.0F, 1.0F, 46.0F)
            .texOffs(204, 218)
            .addBox(-14.0F, -6.0F, 22.0F, 28.0F, 1.0F, 20.0F)
            .texOffs(92, 265)
            .addBox(-14.0F, -18.0F, -22.0F, 28.0F, 6.0F, 8.0F)
            .texOffs(44, 265)
            .addBox(-3.0F, -11.0F, -12.0F, 6.0F, 5.0F, 10.0F)
            .texOffs(188, 282)
            .addBox(3.0F, -9.0F, -12.0F, 8.0F, 3.0F, 8.0F)
            .texOffs(216, 265)
            .addBox(3.0F, -21.0F, -4.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(94, 294)
            .addBox(5.0F, -26.0F, -4.0F, 4.0F, 5.0F, 2.0F)
            .texOffs(220, 282)
            .addBox(-11.0F, -9.0F, -12.0F, 8.0F, 3.0F, 8.0F)
            .texOffs(236, 265)
            .addBox(-11.0F, -21.0F, -4.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(106, 294)
            .addBox(-9.0F, -26.0F, -4.0F, 4.0F, 5.0F, 2.0F)
            .texOffs(0, 282)
            .addBox(-12.0F, -9.0F, 3.0F, 24.0F, 3.0F, 9.0F)
            .texOffs(164, 265)
            .addBox(-12.0F, -21.0F, 12.0F, 24.0F, 12.0F, 2.0F)
            .texOffs(142, 294)
            .addBox(-9.0F, -25.0F, 12.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(154, 294)
            .addBox(-2.0F, -25.0F, 12.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(166, 294)
            .addBox(5.0F, -25.0F, 12.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(256, 294)
            .addBox(-3.0F, -28.0F, -14.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(198, 294)
            .addBox(6.0F, -16.0F, -15.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(342, 294)
            .addBox(1.0F, -19.0F, -14.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(348, 294)
            .addBox(-3.0F, -19.0F, -14.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(13.0F, -6.0F, 26.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(64, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(86, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(108, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(130, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.0F, -6.0F, -27.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(152, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(174, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(196, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(218, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-13.0F, -6.0F, 26.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(240, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(262, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(284, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(306, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.0F, -6.0F, -27.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(328, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(350, 247).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(0, 265).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(22, 265).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 12.0F, 5.0F),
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
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(256, 265)
            .addBox(14.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(264, 265)
            .addBox(-16.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -23.0F, -26.0F, -0.844F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(7.0F, -17.0F, -14.0F, -0.611F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(272, 294)
            .addBox(-4.0F, -4.0F, -1.0F, 8.0F, 1.0F, 2.0F)
            .texOffs(310, 294)
            .addBox(-3.0F, 3.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(336, 282)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(342, 282)
            .addBox(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(228, 294)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(236, 188)
            .addBox(14.0F, -30.0F, -19.0F, 1.0F, 12.0F, 17.0F)
            .texOffs(272, 188)
            .addBox(-15.0F, -30.0F, -19.0F, 1.0F, 12.0F, 17.0F)
            .texOffs(160, 188)
            .addBox(14.0F, -30.0F, 1.0F, 1.0F, 12.0F, 18.0F)
            .texOffs(198, 188)
            .addBox(-15.0F, -30.0F, 1.0F, 1.0F, 12.0F, 18.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(272, 265).addBox(-14.0F, -12.0F, -0.5F, 28.0F, 12.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -23.0F, -26.0F, -0.844F, 0.0F, 0.0F)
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

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(FurdTransitoEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
