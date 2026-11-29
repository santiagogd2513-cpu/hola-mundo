package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SemiTruckEntity;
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

public class SemiTruckModel extends EntityModel<SemiTruckEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "semi_truck"), "main");
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final ModelPart[] wheels;
   private final ModelPart steerL;
   private final ModelPart steerR;
   private final ModelPart steeringWheel;

   public SemiTruckModel(ModelPart root) {
      this.root = root;
      this.body = root.getChild("body");
      this.glass = root.getChild("glass");
      this.steerL = this.body.getChild("steer_l");
      this.steerR = this.body.getChild("steer_r");
      this.wheels = new ModelPart[]{
         this.steerL.getChild("wheel_fl"),
         this.steerR.getChild("wheel_fr"),
         this.body.getChild("wheel_r0l"),
         this.body.getChild("wheel_r0r"),
         this.body.getChild("wheel_r1l"),
         this.body.getChild("wheel_r1r")
      };
      this.steeringWheel = this.body.getChild("steering_tilt").getChild("steering_wheel");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 59)
            .addBox(-10.0F, -13.0F, -54.0F, 20.0F, 4.0F, 46.0F)
            .texOffs(0, 109)
            .addBox(-10.0F, -13.0F, -8.0F, 20.0F, 4.0F, 34.0F)
            .texOffs(108, 109)
            .addBox(-10.0F, -13.0F, 26.0F, 20.0F, 4.0F, 32.0F)
            .texOffs(148, 59)
            .addBox(-12.0F, -19.0F, -52.0F, 24.0F, 7.0F, 32.0F)
            .texOffs(30, 213)
            .addBox(20.0F, -21.0F, 4.0F, 6.0F, 12.0F, 16.0F)
            .texOffs(74, 213)
            .addBox(-26.0F, -21.0F, 4.0F, 6.0F, 12.0F, 16.0F)
            .texOffs(88, 341)
            .addBox(14.0F, -9.0F, 61.0F, 8.0F, 6.0F, 1.0F)
            .texOffs(106, 341)
            .addBox(-22.0F, -9.0F, 61.0F, 8.0F, 6.0F, 1.0F)
            .texOffs(88, 242)
            .addBox(-14.0F, -15.0F, 26.0F, 28.0F, 2.0F, 20.0F)
            .texOffs(222, 328)
            .addBox(-2.0F, -16.0F, 34.0F, 4.0F, 1.0F, 10.0F)
            .texOffs(184, 242)
            .addBox(13.0F, -19.0F, -54.0F, 10.0F, 2.0F, 20.0F)
            .texOffs(244, 242)
            .addBox(-23.0F, -19.0F, -54.0F, 10.0F, 2.0F, 20.0F)
            .texOffs(0, 147)
            .addBox(13.0F, -19.0F, 22.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(84, 147)
            .addBox(-23.0F, -19.0F, 22.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(140, 181)
            .addBox(-19.0F, -15.0F, -18.0F, 38.0F, 2.0F, 28.0F)
            .texOffs(120, 0)
            .addBox(18.0F, -46.0F, -16.0F, 2.0F, 31.0F, 24.0F)
            .texOffs(172, 0)
            .addBox(-20.0F, -46.0F, -16.0F, 2.0F, 31.0F, 24.0F)
            .texOffs(296, 287)
            .addBox(20.0F, -11.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .texOffs(340, 287)
            .addBox(-24.0F, -11.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .texOffs(0, 309)
            .addBox(20.0F, -13.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .texOffs(44, 309)
            .addBox(-24.0F, -13.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .texOffs(212, 341)
            .addBox(20.0F, -34.0F, -14.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(224, 341)
            .addBox(-21.0F, -34.0F, -14.0F, 1.0F, 1.0F, 5.0F)
            .texOffs(168, 147)
            .addBox(-19.0F, -46.0F, 8.0F, 38.0F, 31.0F, 2.0F)
            .texOffs(250, 309)
            .addBox(-14.0F, -32.0F, -20.0F, 28.0F, 10.0F, 5.0F)
            .texOffs(118, 213)
            .addBox(-3.0F, -22.0F, -14.0F, 6.0F, 7.0F, 18.0F)
            .texOffs(80, 341)
            .addBox(-1.0F, -28.0F, -10.0F, 2.0F, 6.0F, 2.0F)
            .texOffs(166, 213)
            .addBox(-17.0F, -21.0F, 10.0F, 34.0F, 6.0F, 18.0F)
            .texOffs(260, 59)
            .addBox(-19.0F, -52.0F, 28.0F, 38.0F, 37.0F, 2.0F)
            .texOffs(130, 328)
            .addBox(3.0F, -17.0F, -9.0F, 10.0F, 2.0F, 10.0F)
            .texOffs(112, 309)
            .addBox(3.0F, -31.0F, 1.0F, 10.0F, 14.0F, 2.0F)
            .texOffs(124, 341)
            .addBox(5.0F, -36.0F, 1.0F, 6.0F, 5.0F, 2.0F)
            .texOffs(170, 328)
            .addBox(-13.0F, -17.0F, -9.0F, 10.0F, 2.0F, 10.0F)
            .texOffs(136, 309)
            .addBox(-13.0F, -31.0F, 1.0F, 10.0F, 14.0F, 2.0F)
            .texOffs(140, 341)
            .addBox(-11.0F, -36.0F, 1.0F, 6.0F, 5.0F, 2.0F)
            .texOffs(68, 341)
            .addBox(7.0F, -27.0F, -16.0F, 2.0F, 5.0F, 4.0F)
            .texOffs(128, 351)
            .addBox(1.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(134, 351)
            .addBox(-3.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(140, 351)
            .addBox(-9.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(146, 351)
            .addBox(-6.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(224, 0)
            .addBox(-15.0F, -37.0F, -52.0F, 30.0F, 18.0F, 34.0F)
            .texOffs(272, 181)
            .addBox(-6.0F, -39.0F, -50.0F, 12.0F, 2.0F, 28.0F)
            .texOffs(0, 242)
            .addBox(-20.0F, -24.0F, -20.0F, 40.0F, 9.0F, 4.0F)
            .texOffs(304, 242)
            .addBox(-12.0F, -37.0F, -54.0F, 24.0F, 20.0F, 2.0F)
            .texOffs(236, 341)
            .addBox(-13.0F, -39.0F, -55.0F, 26.0F, 2.0F, 3.0F)
            .texOffs(316, 309)
            .addBox(15.0F, -30.0F, -52.0F, 6.0F, 8.0F, 6.0F)
            .texOffs(340, 309)
            .addBox(-21.0F, -30.0F, -52.0F, 6.0F, 8.0F, 6.0F)
            .texOffs(0, 328)
            .addBox(-21.0F, -16.0F, -60.0F, 42.0F, 7.0F, 6.0F)
            .texOffs(0, 341)
            .addBox(-14.0F, -9.0F, -56.0F, 28.0F, 4.0F, 6.0F)
            .texOffs(330, 341)
            .addBox(8.0F, -13.0F, -61.0F, 4.0F, 3.0F, 1.0F)
            .texOffs(340, 341)
            .addBox(-12.0F, -13.0F, -61.0F, 4.0F, 3.0F, 1.0F)
            .texOffs(294, 341)
            .addBox(-5.0F, -14.0F, -61.0F, 10.0F, 4.0F, 1.0F)
            .texOffs(0, 181)
            .addBox(-20.0F, -48.0F, -20.0F, 40.0F, 2.0F, 30.0F)
            .texOffs(250, 328)
            .addBox(-20.0F, -46.0F, -26.0F, 40.0F, 2.0F, 8.0F)
            .texOffs(0, 0)
            .addBox(-20.0F, -54.0F, 10.0F, 40.0F, 39.0F, 20.0F)
            .texOffs(88, 309)
            .addBox(18.0F, -46.0F, -20.0F, 2.0F, 14.0F, 4.0F)
            .texOffs(100, 309)
            .addBox(-20.0F, -46.0F, -20.0F, 2.0F, 14.0F, 4.0F)
            .texOffs(304, 109)
            .addBox(18.0F, -46.0F, 6.0F, 2.0F, 31.0F, 4.0F)
            .texOffs(316, 109)
            .addBox(-20.0F, -46.0F, 6.0F, 2.0F, 31.0F, 4.0F)
            .texOffs(202, 351)
            .addBox(20.0F, -37.0F, -15.0F, 4.0F, 1.0F, 1.0F)
            .texOffs(212, 351)
            .addBox(-24.0F, -37.0F, -15.0F, 4.0F, 1.0F, 1.0F)
            .texOffs(264, 287)
            .addBox(24.0F, -40.0F, -17.0F, 2.0F, 14.0F, 6.0F)
            .texOffs(280, 287)
            .addBox(-26.0F, -40.0F, -17.0F, 2.0F, 14.0F, 6.0F)
            .texOffs(132, 59)
            .addBox(21.0F, -62.0F, 10.0F, 2.0F, 48.0F, 2.0F)
            .texOffs(140, 59)
            .addBox(-23.0F, -62.0F, 10.0F, 2.0F, 48.0F, 2.0F)
            .texOffs(180, 341)
            .addBox(21.0F, -64.0F, 9.0F, 4.0F, 2.0F, 4.0F)
            .texOffs(196, 341)
            .addBox(-25.0F, -64.0F, 9.0F, 4.0F, 2.0F, 4.0F)
            .texOffs(152, 351)
            .addBox(-13.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(158, 351)
            .addBox(-7.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(164, 351)
            .addBox(-1.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(170, 351)
            .addBox(5.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(176, 351)
            .addBox(11.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(156, 341)
            .addBox(12.0F, -18.0F, 61.0F, 5.0F, 6.0F, 1.0F)
            .texOffs(168, 341)
            .addBox(-17.0F, -18.0F, 61.0F, 5.0F, 6.0F, 1.0F)
            .texOffs(352, 181)
            .addBox(20.0F, -51.0F, 13.0F, 1.0F, 15.0F, 14.0F)
            .texOffs(0, 213)
            .addBox(-21.0F, -51.0F, 13.0F, 1.0F, 15.0F, 14.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(18.0F, -8.0F, -44.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(56, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(82, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(108, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(134, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l = p_body.addOrReplaceChild("wheel_r0l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 30.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r0l_t0 = p_wheel_r0l.addOrReplaceChild(
         "wheel_r0l_t0",
         CubeListBuilder.create().texOffs(356, 242).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t1 = p_wheel_r0l.addOrReplaceChild(
         "wheel_r0l_t1",
         CubeListBuilder.create().texOffs(0, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t2 = p_wheel_r0l.addOrReplaceChild(
         "wheel_r0l_t2",
         CubeListBuilder.create().texOffs(28, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t3 = p_wheel_r0l.addOrReplaceChild(
         "wheel_r0l_t3",
         CubeListBuilder.create().texOffs(56, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l = p_body.addOrReplaceChild("wheel_r1l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 46.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r1l_t0 = p_wheel_r1l.addOrReplaceChild(
         "wheel_r1l_t0", CubeListBuilder.create().texOffs(84, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t1 = p_wheel_r1l.addOrReplaceChild(
         "wheel_r1l_t1",
         CubeListBuilder.create().texOffs(112, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t2 = p_wheel_r1l.addOrReplaceChild(
         "wheel_r1l_t2",
         CubeListBuilder.create().texOffs(140, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t3 = p_wheel_r1l.addOrReplaceChild(
         "wheel_r1l_t3",
         CubeListBuilder.create().texOffs(168, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-18.0F, -8.0F, -44.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(160, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(186, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(212, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(238, 287).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r = p_body.addOrReplaceChild("wheel_r0r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 30.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r0r_t0 = p_wheel_r0r.addOrReplaceChild(
         "wheel_r0r_t0",
         CubeListBuilder.create().texOffs(196, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t1 = p_wheel_r0r.addOrReplaceChild(
         "wheel_r0r_t1",
         CubeListBuilder.create().texOffs(224, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t2 = p_wheel_r0r.addOrReplaceChild(
         "wheel_r0r_t2",
         CubeListBuilder.create().texOffs(252, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t3 = p_wheel_r0r.addOrReplaceChild(
         "wheel_r0r_t3",
         CubeListBuilder.create().texOffs(280, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r = p_body.addOrReplaceChild("wheel_r1r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 46.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r1r_t0 = p_wheel_r1r.addOrReplaceChild(
         "wheel_r1r_t0",
         CubeListBuilder.create().texOffs(308, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t1 = p_wheel_r1r.addOrReplaceChild(
         "wheel_r1r_t1",
         CubeListBuilder.create().texOffs(336, 265).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t2 = p_wheel_r1r.addOrReplaceChild(
         "wheel_r1r_t2",
         CubeListBuilder.create().texOffs(0, 287).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t3 = p_wheel_r1r.addOrReplaceChild(
         "wheel_r1r_t3",
         CubeListBuilder.create().texOffs(28, 287).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(8.0F, -28.0F, -12.0F, -0.628F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(76, 351)
            .addBox(-5.0F, -6.0F, -1.0F, 11.0F, 1.0F, 2.0F)
            .texOffs(102, 351)
            .addBox(-5.0F, 5.0F, -1.0F, 11.0F, 1.0F, 2.0F)
            .texOffs(210, 328)
            .addBox(5.0F, -5.0F, -1.0F, 1.0F, 10.0F, 2.0F)
            .texOffs(216, 328)
            .addBox(-5.0F, -5.0F, -1.0F, 1.0F, 10.0F, 2.0F)
            .texOffs(316, 341)
            .addBox(-2.0F, -2.0F, -1.0F, 5.0F, 3.0F, 2.0F)
            .texOffs(182, 351)
            .addBox(-4.0F, -1.0F, -1.0F, 9.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(160, 309)
            .addBox(18.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .texOffs(168, 309)
            .addBox(-20.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .texOffs(0, 351)
            .addBox(-18.0F, -15.0F, -1.0F, 36.0F, 1.0F, 2.0F)
            .texOffs(160, 309)
            .addBox(18.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(168, 309)
            .addBox(-20.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(0, 351)
            .addBox(-18.0F, 8.0F, -1.0F, 36.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -32.0F, -20.0F, -0.14F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(212, 109)
            .addBox(19.0F, -46.0F, -16.0F, 1.0F, 13.0F, 22.0F)
            .texOffs(258, 109)
            .addBox(-20.0F, -46.0F, -16.0F, 1.0F, 13.0F, 22.0F)
            .texOffs(270, 213)
            .addBox(20.0F, -50.0F, 14.0F, 1.0F, 12.0F, 12.0F)
            .texOffs(296, 213)
            .addBox(-21.0F, -50.0F, 14.0F, 1.0F, 12.0F, 12.0F)
            .texOffs(96, 328)
            .addBox(-8.0F, -40.0F, 9.0F, 16.0F, 12.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create()
            .texOffs(176, 309)
            .addBox(-18.0F, -14.0F, -0.5F, 36.0F, 14.0F, 1.0F)
            .texOffs(176, 309)
            .addBox(-18.0F, 0.0F, -0.5F, 36.0F, 8.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -32.0F, -20.0F, -0.14F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 384, 384);
   }

   public void pose(float wheelRot, float steerRot) {
      for (ModelPart wheel : this.wheels) {
         wheel.xRot = wheelRot;
      }

      this.steerL.yRot = steerRot;
      this.steerR.yRot = steerRot;
      this.steeringWheel.zRot = -steerRot * 2.5F;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(SemiTruckEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
