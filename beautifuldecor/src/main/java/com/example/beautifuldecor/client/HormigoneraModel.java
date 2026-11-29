package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HormigoneraEntity;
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

public class HormigoneraModel extends EntityModel<HormigoneraEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "hormigonera"), "main");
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
   private final ModelPart drum;

   public HormigoneraModel(ModelPart root) {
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
      this.drum = this.body.getChild("drum_tilt").getChild("drum");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(6.0F, -14.0F, -44.0F, 4.0F, 4.0F, 96.0F)
            .texOffs(200, 0)
            .addBox(-10.0F, -14.0F, -44.0F, 4.0F, 4.0F, 96.0F)
            .texOffs(0, 346)
            .addBox(-10.0F, -13.0F, -38.0F, 20.0F, 3.0F, 4.0F)
            .texOffs(48, 346)
            .addBox(-10.0F, -13.0F, 44.0F, 20.0F, 3.0F, 4.0F)
            .texOffs(284, 180)
            .addBox(9.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .texOffs(320, 180)
            .addBox(-11.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .texOffs(148, 332)
            .addBox(-16.0F, -13.0F, -49.0F, 32.0F, 5.0F, 5.0F)
            .texOffs(378, 346)
            .addBox(-4.0F, -11.0F, -50.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(176, 260)
            .addBox(13.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .texOffs(224, 260)
            .addBox(-17.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .texOffs(482, 310)
            .addBox(14.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .texOffs(0, 332)
            .addBox(-17.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .texOffs(346, 310)
            .addBox(-16.0F, -24.0F, -44.0F, 32.0F, 10.0F, 4.0F)
            .texOffs(362, 332)
            .addBox(-10.0F, -23.0F, -45.0F, 20.0F, 8.0F, 1.0F)
            .texOffs(280, 346)
            .addBox(11.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(290, 346)
            .addBox(-15.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(96, 346)
            .addBox(-16.0F, -38.0F, -44.0F, 32.0F, 2.0F, 4.0F)
            .texOffs(298, 310)
            .addBox(14.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(310, 310)
            .addBox(-16.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(472, 180)
            .addBox(14.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .texOffs(0, 260)
            .addBox(-16.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .texOffs(322, 310)
            .addBox(14.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(334, 310)
            .addBox(-16.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(310, 346)
            .addBox(16.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(320, 346)
            .addBox(-17.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(412, 346)
            .addBox(14.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(424, 346)
            .addBox(-18.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(128, 332)
            .addBox(18.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .texOffs(138, 332)
            .addBox(-20.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .texOffs(356, 180)
            .addBox(-16.0F, -40.0F, -46.0F, 32.0F, 2.0F, 26.0F)
            .texOffs(168, 346)
            .addBox(-14.0F, -38.0F, -48.0F, 28.0F, 2.0F, 4.0F)
            .texOffs(108, 260)
            .addBox(-16.0F, -38.0F, -20.0F, 32.0F, 24.0F, 2.0F)
            .texOffs(272, 260)
            .addBox(-14.0F, -14.0F, -40.0F, 28.0F, 2.0F, 20.0F)
            .texOffs(222, 332)
            .addBox(-14.0F, -24.0F, -40.0F, 28.0F, 6.0F, 4.0F)
            .texOffs(286, 332)
            .addBox(3.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(30, 332)
            .addBox(3.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(232, 346)
            .addBox(5.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(318, 332)
            .addBox(-11.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(50, 332)
            .addBox(-11.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(244, 346)
            .addBox(-9.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(300, 346)
            .addBox(6.0F, -25.0F, -38.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(436, 346)
            .addBox(1.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(442, 346)
            .addBox(-3.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(448, 346)
            .addBox(-7.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(132, 180)
            .addBox(-12.0F, -18.0F, -6.0F, 24.0F, 4.0F, 52.0F)
            .texOffs(222, 310)
            .addBox(-8.0F, -24.0F, -6.0F, 16.0F, 10.0F, 6.0F)
            .texOffs(0, 288)
            .addBox(-8.0F, -30.0F, 40.0F, 16.0F, 16.0F, 6.0F)
            .texOffs(52, 310)
            .addBox(15.0F, -34.0F, 42.0F, 1.0F, 20.0F, 2.0F)
            .texOffs(58, 310)
            .addBox(-16.0F, -34.0F, 42.0F, 1.0F, 20.0F, 2.0F)
            .texOffs(170, 310)
            .addBox(-5.0F, -26.0F, 46.0F, 10.0F, 2.0F, 16.0F)
            .texOffs(64, 310)
            .addBox(5.0F, -28.0F, 46.0F, 1.0F, 4.0F, 16.0F)
            .texOffs(98, 310)
            .addBox(-6.0F, -28.0F, 46.0F, 1.0F, 4.0F, 16.0F)
            .texOffs(418, 310)
            .addBox(-12.0F, -16.0F, 44.0F, 24.0F, 6.0F, 8.0F)
            .texOffs(256, 346)
            .addBox(10.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(268, 346)
            .addBox(-15.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(340, 346)
            .addBox(-4.0F, -11.0F, 52.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(404, 332)
            .addBox(-15.0F, -12.0F, 50.0F, 30.0F, 4.0F, 4.0F)
            .texOffs(368, 260)
            .addBox(8.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F)
            .texOffs(424, 260)
            .addBox(-16.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(44, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(80, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(116, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(152, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(332, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(358, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(384, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(410, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0",
         CubeListBuilder.create().texOffs(188, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(224, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(260, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(296, 288).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(436, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(462, 288).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(0, 310).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(26, 310).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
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
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(7.0F, -26.0F, -34.0F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(358, 346)
            .addBox(-4.0F, -5.0F, -1.0F, 8.0F, 1.0F, 2.0F)
            .texOffs(396, 346)
            .addBox(-3.0F, 4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(350, 332)
            .addBox(4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(356, 332)
            .addBox(-5.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(330, 346)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_drum_tilt = p_body.addOrReplaceChild("drum_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -36.0F, 20.0F, 0.209F, 0.0F, 0.0F));
      PartDefinition p_drum = p_drum_tilt.addOrReplaceChild(
         "drum",
         CubeListBuilder.create()
            .texOffs(132, 310)
            .addBox(-7.0F, -7.0F, -33.0F, 14.0F, 14.0F, 5.0F)
            .texOffs(266, 310)
            .addBox(-7.0F, -7.0F, 28.0F, 14.0F, 14.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4F)
      );
      PartDefinition p_drum_s0 = p_drum.addOrReplaceChild(
         "drum_s0", CubeListBuilder.create().texOffs(0, 100).addBox(-5.0F, -12.0F, -28.0F, 10.0F, 24.0F, 56.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_drum_s1 = p_drum.addOrReplaceChild(
         "drum_s1",
         CubeListBuilder.create().texOffs(132, 100).addBox(-5.0F, -12.0F, -28.0F, 10.0F, 24.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_drum_s2 = p_drum.addOrReplaceChild(
         "drum_s2",
         CubeListBuilder.create().texOffs(264, 100).addBox(-5.0F, -12.0F, -28.0F, 10.0F, 24.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_drum_s3 = p_drum.addOrReplaceChild(
         "drum_s3",
         CubeListBuilder.create().texOffs(0, 180).addBox(-5.0F, -12.0F, -28.0F, 10.0F, 24.0F, 56.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(70, 332)
            .addBox(-14.0F, -36.0F, -44.0F, 28.0F, 12.0F, 1.0F)
            .texOffs(40, 260)
            .addBox(14.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(74, 260)
            .addBox(-15.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 512, 384);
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

   public void setDrum(float rad) {
      this.drum.zRot = rad;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(HormigoneraEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
