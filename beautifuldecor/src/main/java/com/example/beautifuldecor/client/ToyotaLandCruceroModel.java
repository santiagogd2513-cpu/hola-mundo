package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ToyotaLandCruceroEntity;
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

public class ToyotaLandCruceroModel extends EntityModel<ToyotaLandCruceroEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "toyota_land_crucero"), "main");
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

   public ToyotaLandCruceroModel(ModelPart root) {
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
            .addBox(-12.0F, -5.0F, -38.0F, 24.0F, 2.0F, 75.0F)
            .texOffs(36, 166)
            .addBox(8.0F, -20.0F, -32.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(68, 166)
            .addBox(-10.0F, -20.0F, -32.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(100, 166)
            .addBox(8.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(132, 166)
            .addBox(-10.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(216, 195)
            .addBox(-12.0F, -19.0F, -38.0F, 24.0F, 11.0F, 6.0F)
            .texOffs(136, 195)
            .addBox(-12.0F, -23.0F, -38.0F, 24.0F, 4.0F, 16.0F)
            .texOffs(60, 262)
            .addBox(-12.0F, -23.0F, -22.0F, 24.0F, 4.0F, 3.0F)
            .texOffs(148, 129)
            .addBox(12.0F, -23.0F, -38.0F, 3.0F, 11.0F, 20.0F)
            .texOffs(194, 129)
            .addBox(-15.0F, -23.0F, -38.0F, 3.0F, 11.0F, 20.0F)
            .texOffs(84, 251)
            .addBox(12.0F, -12.0F, -38.0F, 3.0F, 4.0F, 6.0F)
            .texOffs(102, 251)
            .addBox(-15.0F, -12.0F, -38.0F, 3.0F, 4.0F, 6.0F)
            .texOffs(260, 237)
            .addBox(-15.0F, -8.0F, -41.0F, 30.0F, 4.0F, 7.0F)
            .texOffs(298, 251)
            .addBox(-9.0F, -18.0F, -39.0F, 18.0F, 7.0F, 1.0F)
            .texOffs(114, 262)
            .addBox(9.0F, -19.0F, -39.0F, 4.0F, 6.0F, 1.0F)
            .texOffs(124, 262)
            .addBox(-13.0F, -19.0F, -39.0F, 4.0F, 6.0F, 1.0F)
            .texOffs(312, 262)
            .addBox(-4.0F, -6.0F, -42.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(240, 129)
            .addBox(13.0F, -18.0F, -17.0F, 2.0F, 12.0F, 19.0F)
            .texOffs(282, 129)
            .addBox(-15.0F, -18.0F, -17.0F, 2.0F, 12.0F, 19.0F)
            .texOffs(164, 166)
            .addBox(13.0F, -18.0F, 4.0F, 2.0F, 12.0F, 14.0F)
            .texOffs(196, 166)
            .addBox(-15.0F, -18.0F, 4.0F, 2.0F, 12.0F, 14.0F)
            .texOffs(32, 237)
            .addBox(13.0F, -18.0F, 2.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(40, 237)
            .addBox(-15.0F, -18.0F, 2.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(48, 237)
            .addBox(13.0F, -30.0F, 2.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(56, 237)
            .addBox(-15.0F, -30.0F, 2.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(56, 195)
            .addBox(13.0F, -18.0F, 18.0F, 2.0F, 6.0F, 18.0F)
            .texOffs(96, 195)
            .addBox(-15.0F, -18.0F, 18.0F, 2.0F, 6.0F, 18.0F)
            .texOffs(228, 237)
            .addBox(13.0F, -12.0F, 30.0F, 2.0F, 6.0F, 6.0F)
            .texOffs(244, 237)
            .addBox(-15.0F, -12.0F, 30.0F, 2.0F, 6.0F, 6.0F)
            .texOffs(64, 237)
            .addBox(13.0F, -30.0F, 18.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(72, 237)
            .addBox(-15.0F, -30.0F, 18.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(80, 237)
            .addBox(13.0F, -30.0F, 34.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(88, 237)
            .addBox(-15.0F, -30.0F, 34.0F, 2.0F, 12.0F, 2.0F)
            .texOffs(0, 77)
            .addBox(13.0F, -32.0F, -14.0F, 2.0F, 2.0F, 50.0F)
            .texOffs(104, 77)
            .addBox(-15.0F, -32.0F, -14.0F, 2.0F, 2.0F, 50.0F)
            .texOffs(218, 262)
            .addBox(15.0F, -14.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(228, 262)
            .addBox(-16.0F, -14.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(238, 262)
            .addBox(15.0F, -14.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(248, 262)
            .addBox(-16.0F, -14.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(358, 262)
            .addBox(13.0F, -23.0F, -18.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(366, 262)
            .addBox(-15.0F, -23.0F, -18.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(336, 251)
            .addBox(15.0F, -25.0F, -18.0F, 2.0F, 5.0F, 3.0F)
            .texOffs(346, 251)
            .addBox(-17.0F, -25.0F, -18.0F, 2.0F, 5.0F, 3.0F)
            .texOffs(208, 77)
            .addBox(-13.0F, -32.0F, -14.0F, 26.0F, 1.0F, 50.0F)
            .texOffs(0, 129)
            .addBox(11.0F, -33.0F, -6.0F, 1.0F, 1.0F, 36.0F)
            .texOffs(74, 129)
            .addBox(-12.0F, -33.0F, -6.0F, 1.0F, 1.0F, 36.0F)
            .texOffs(6, 269)
            .addBox(-12.0F, -33.0F, 29.0F, 24.0F, 1.0F, 1.0F)
            .texOffs(56, 269)
            .addBox(-12.0F, -33.0F, 11.0F, 24.0F, 1.0F, 1.0F)
            .texOffs(106, 269)
            .addBox(-12.0F, -33.0F, -6.0F, 24.0F, 1.0F, 1.0F)
            .texOffs(0, 195)
            .addBox(-13.0F, -31.0F, 36.0F, 26.0F, 23.0F, 2.0F)
            .texOffs(0, 251)
            .addBox(10.0F, -22.0F, 38.0F, 4.0F, 10.0F, 1.0F)
            .texOffs(10, 251)
            .addBox(-14.0F, -22.0F, 38.0F, 4.0F, 10.0F, 1.0F)
            .texOffs(260, 220)
            .addBox(-6.0F, -26.0F, 38.0F, 12.0F, 12.0F, 4.0F)
            .texOffs(278, 262)
            .addBox(-4.0F, -11.0F, 38.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(120, 251)
            .addBox(-14.0F, -9.0F, 37.0F, 28.0F, 5.0F, 4.0F)
            .texOffs(198, 0)
            .addBox(-12.0F, -5.0F, -20.0F, 24.0F, 1.0F, 54.0F)
            .texOffs(96, 237)
            .addBox(-12.0F, -16.0F, -19.0F, 24.0F, 6.0F, 7.0F)
            .texOffs(276, 195)
            .addBox(-2.0F, -11.0F, -10.0F, 4.0F, 5.0F, 12.0F)
            .texOffs(20, 251)
            .addBox(2.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(344, 220)
            .addBox(2.0F, -21.0F, 0.0F, 8.0F, 13.0F, 2.0F)
            .texOffs(134, 262)
            .addBox(4.0F, -25.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(52, 251)
            .addBox(-10.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(364, 220)
            .addBox(-10.0F, -21.0F, 0.0F, 8.0F, 13.0F, 2.0F)
            .texOffs(146, 262)
            .addBox(-8.0F, -25.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(184, 251)
            .addBox(-12.0F, -8.0F, 6.0F, 24.0F, 2.0F, 7.0F)
            .texOffs(292, 220)
            .addBox(-12.0F, -21.0F, 13.0F, 24.0F, 13.0F, 2.0F)
            .texOffs(158, 262)
            .addBox(-8.0F, -25.0F, 13.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(170, 262)
            .addBox(-2.0F, -25.0F, 13.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(182, 262)
            .addBox(4.0F, -25.0F, 13.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(246, 251)
            .addBox(2.0F, -8.0F, 21.0F, 6.0F, 2.0F, 7.0F)
            .texOffs(0, 237)
            .addBox(2.0F, -20.0F, 28.0F, 6.0F, 12.0F, 2.0F)
            .texOffs(194, 262)
            .addBox(3.0F, -24.0F, 28.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(272, 251)
            .addBox(-8.0F, -8.0F, 21.0F, 6.0F, 2.0F, 7.0F)
            .texOffs(16, 237)
            .addBox(-8.0F, -20.0F, 28.0F, 6.0F, 12.0F, 2.0F)
            .texOffs(206, 262)
            .addBox(-7.0F, -24.0F, 28.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(0, 262)
            .addBox(-12.0F, -6.0F, 30.0F, 24.0F, 1.0F, 6.0F)
            .texOffs(296, 262)
            .addBox(-3.0F, -28.0F, -12.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(268, 262)
            .addBox(5.0F, -14.0F, -13.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(374, 262)
            .addBox(1.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(0, 269)
            .addBox(-3.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(308, 195).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(328, 195).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(348, 195).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(0, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(12.5F, -6.0F, -25.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(20, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(40, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(60, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(80, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(100, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(120, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(140, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(160, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-12.5F, -6.0F, -25.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(180, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(200, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(220, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(240, 220).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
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
            .texOffs(158, 237)
            .addBox(13.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F)
            .texOffs(166, 237)
            .addBox(-15.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -23.0F, -19.0F, -0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(6.0F, -16.0F, -11.0F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(330, 262)
            .addBox(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(346, 262)
            .addBox(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(356, 251)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(362, 251)
            .addBox(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(258, 262)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(324, 129)
            .addBox(13.0F, -30.0F, -15.0F, 1.0F, 12.0F, 17.0F)
            .texOffs(0, 166)
            .addBox(-14.0F, -30.0F, -15.0F, 1.0F, 12.0F, 17.0F)
            .texOffs(228, 166)
            .addBox(13.0F, -30.0F, 4.0F, 1.0F, 12.0F, 14.0F)
            .texOffs(258, 166)
            .addBox(-14.0F, -30.0F, 4.0F, 1.0F, 12.0F, 14.0F)
            .texOffs(288, 166)
            .addBox(13.0F, -30.0F, 20.0F, 1.0F, 12.0F, 14.0F)
            .texOffs(318, 166)
            .addBox(-14.0F, -30.0F, 20.0F, 1.0F, 12.0F, 14.0F)
            .texOffs(334, 237)
            .addBox(-10.0F, -30.0F, 36.0F, 20.0F, 10.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(174, 237).addBox(-13.0F, -11.0F, -0.5F, 26.0F, 11.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -23.0F, -19.0F, -0.785F, 0.0F, 0.0F)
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

   public void setupAnim(ToyotaLandCruceroEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
