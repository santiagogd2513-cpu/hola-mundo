package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VolquetaEntity;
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

public class VolquetaModel extends EntityModel<VolquetaEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "volqueta"), "main");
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
   private final ModelPart bed;
   private final ModelPart loadSand;
   private final ModelPart loadGravel;
   private final ModelPart loadAsphalt;
   private final ModelPart loadConcrete;

   public VolquetaModel(ModelPart root) {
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
      this.bed = this.body.getChild("bed");
      this.loadSand = this.bed.getChild("load_sand");
      this.loadGravel = this.bed.getChild("load_gravel");
      this.loadAsphalt = this.bed.getChild("load_asphalt");
      this.loadConcrete = this.bed.getChild("load_concrete");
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
            .texOffs(0, 418)
            .addBox(-10.0F, -13.0F, -38.0F, 20.0F, 3.0F, 4.0F)
            .texOffs(48, 418)
            .addBox(-10.0F, -13.0F, 44.0F, 20.0F, 3.0F, 4.0F)
            .texOffs(448, 256)
            .addBox(9.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .texOffs(0, 330)
            .addBox(-11.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .texOffs(148, 404)
            .addBox(-16.0F, -13.0F, -49.0F, 32.0F, 5.0F, 5.0F)
            .texOffs(442, 418)
            .addBox(-4.0F, -11.0F, -50.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(368, 330)
            .addBox(13.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .texOffs(416, 330)
            .addBox(-17.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .texOffs(456, 382)
            .addBox(14.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .texOffs(0, 404)
            .addBox(-17.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .texOffs(256, 382)
            .addBox(-16.0F, -24.0F, -44.0F, 32.0F, 10.0F, 4.0F)
            .texOffs(362, 404)
            .addBox(-10.0F, -23.0F, -45.0F, 20.0F, 8.0F, 1.0F)
            .texOffs(280, 418)
            .addBox(11.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(290, 418)
            .addBox(-15.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(96, 418)
            .addBox(-16.0F, -38.0F, -44.0F, 32.0F, 2.0F, 4.0F)
            .texOffs(208, 382)
            .addBox(14.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(220, 382)
            .addBox(-16.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(152, 330)
            .addBox(14.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .texOffs(192, 330)
            .addBox(-16.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .texOffs(232, 382)
            .addBox(14.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(244, 382)
            .addBox(-16.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .texOffs(310, 418)
            .addBox(16.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(320, 418)
            .addBox(-17.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(476, 418)
            .addBox(14.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(488, 418)
            .addBox(-18.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(128, 404)
            .addBox(18.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .texOffs(138, 404)
            .addBox(-20.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .texOffs(36, 330)
            .addBox(-16.0F, -40.0F, -46.0F, 32.0F, 2.0F, 26.0F)
            .texOffs(168, 418)
            .addBox(-14.0F, -38.0F, -48.0F, 28.0F, 2.0F, 4.0F)
            .texOffs(300, 330)
            .addBox(-16.0F, -38.0F, -20.0F, 32.0F, 24.0F, 2.0F)
            .texOffs(0, 360)
            .addBox(-14.0F, -14.0F, -40.0F, 28.0F, 2.0F, 20.0F)
            .texOffs(222, 404)
            .addBox(-14.0F, -24.0F, -40.0F, 28.0F, 6.0F, 4.0F)
            .texOffs(286, 404)
            .addBox(3.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(30, 404)
            .addBox(3.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(232, 418)
            .addBox(5.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(318, 404)
            .addBox(-11.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(50, 404)
            .addBox(-11.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(244, 418)
            .addBox(-9.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(300, 418)
            .addBox(6.0F, -25.0F, -38.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(500, 418)
            .addBox(1.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(506, 418)
            .addBox(-3.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(0, 425)
            .addBox(-7.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(392, 382)
            .addBox(-12.0F, -16.0F, 44.0F, 24.0F, 6.0F, 8.0F)
            .texOffs(256, 418)
            .addBox(10.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(268, 418)
            .addBox(-15.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(404, 418)
            .addBox(-4.0F, -11.0F, 52.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(404, 404)
            .addBox(-15.0F, -12.0F, 50.0F, 30.0F, 4.0F, 4.0F)
            .texOffs(96, 360)
            .addBox(8.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F)
            .texOffs(152, 360)
            .addBox(-16.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0",
         CubeListBuilder.create().texOffs(208, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(244, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(280, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(316, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(0, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(26, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(52, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(78, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0",
         CubeListBuilder.create().texOffs(352, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(388, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(424, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(460, 360).addBox(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(104, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(130, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(156, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(182, 382).addBox(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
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
            .texOffs(422, 418)
            .addBox(-4.0F, -5.0F, -1.0F, 8.0F, 1.0F, 2.0F)
            .texOffs(460, 418)
            .addBox(-3.0F, 4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(350, 404)
            .addBox(4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(356, 404)
            .addBox(-5.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .texOffs(330, 418)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bed = p_body.addOrReplaceChild(
         "bed",
         CubeListBuilder.create()
            .texOffs(180, 256)
            .addBox(-15.0F, -2.0F, -66.0F, 30.0F, 2.0F, 66.0F)
            .texOffs(0, 100)
            .addBox(15.0F, -16.0F, -66.0F, 2.0F, 16.0F, 66.0F)
            .texOffs(136, 100)
            .addBox(-17.0F, -16.0F, -66.0F, 2.0F, 16.0F, 66.0F)
            .texOffs(372, 256)
            .addBox(-17.0F, -26.0F, -70.0F, 34.0F, 26.0F, 4.0F)
            .texOffs(328, 382)
            .addBox(-15.0F, -14.0F, 0.0F, 30.0F, 12.0F, 2.0F)
            .texOffs(340, 418)
            .addBox(-15.0F, -16.0F, -66.0F, 30.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, -16.0F, 50.0F)
      );
      PartDefinition p_load_sand = p_bed.addOrReplaceChild(
         "load_sand",
         CubeListBuilder.create().texOffs(272, 100).addBox(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.offset(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_gravel = p_bed.addOrReplaceChild(
         "load_gravel",
         CubeListBuilder.create().texOffs(0, 182).addBox(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.offset(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_asphalt = p_bed.addOrReplaceChild(
         "load_asphalt",
         CubeListBuilder.create().texOffs(180, 182).addBox(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.offset(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_concrete = p_bed.addOrReplaceChild(
         "load_concrete",
         CubeListBuilder.create().texOffs(0, 256).addBox(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.offset(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(70, 404)
            .addBox(-14.0F, -36.0F, -44.0F, 28.0F, 12.0F, 1.0F)
            .texOffs(232, 330)
            .addBox(14.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(266, 330)
            .addBox(-15.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 512, 512);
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

   public void setTilt(float tilt) {
      this.bed.xRot = -tilt * 0.733F;
   }

   public void setLoad(int kind, float fill) {
      this.loadSand.visible = kind == 1 && fill > 0.0F;
      this.loadGravel.visible = kind == 2 && fill > 0.0F;
      this.loadAsphalt.visible = kind == 3 && fill > 0.0F;
      this.loadConcrete.visible = kind == 4 && fill > 0.0F;
      float y = Math.max(0.05F, fill);
      this.loadSand.yScale = y;
      this.loadGravel.yScale = y;
      this.loadAsphalt.yScale = y;
      this.loadConcrete.yScale = y;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(VolquetaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
