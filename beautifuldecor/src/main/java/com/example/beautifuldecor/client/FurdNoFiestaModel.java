package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.FurdNoFiestaEntity;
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

public class FurdNoFiestaModel extends EntityModel<FurdNoFiestaEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "furd_nofiesta"), "main");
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

   public FurdNoFiestaModel(ModelPart root) {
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
            .addBox(-12.0F, -4.0F, -32.0F, 24.0F, 1.0F, 62.0F)
            .texOffs(84, 132)
            .addBox(7.0F, -14.0F, -26.0F, 2.0F, 9.0F, 12.0F)
            .texOffs(112, 132)
            .addBox(-9.0F, -14.0F, -26.0F, 2.0F, 9.0F, 12.0F)
            .texOffs(140, 132)
            .addBox(7.0F, -14.0F, 13.0F, 2.0F, 9.0F, 12.0F)
            .texOffs(168, 132)
            .addBox(-9.0F, -14.0F, 13.0F, 2.0F, 9.0F, 12.0F)
            .texOffs(186, 187)
            .addBox(-12.0F, -11.0F, -32.0F, 24.0F, 6.0F, 6.0F)
            .texOffs(0, 132)
            .addBox(-12.0F, -14.0F, -32.0F, 24.0F, 3.0F, 18.0F)
            .texOffs(170, 106)
            .addBox(12.0F, -14.0F, -32.0F, 2.0F, 4.0F, 18.0F)
            .texOffs(210, 106)
            .addBox(-14.0F, -14.0F, -32.0F, 2.0F, 4.0F, 18.0F)
            .texOffs(216, 201)
            .addBox(12.0F, -10.0F, -32.0F, 2.0F, 5.0F, 6.0F)
            .texOffs(232, 201)
            .addBox(-14.0F, -10.0F, -32.0F, 2.0F, 5.0F, 6.0F)
            .texOffs(84, 232)
            .addBox(-13.0F, -7.0F, -33.0F, 26.0F, 3.0F, 3.0F)
            .texOffs(52, 239)
            .addBox(-6.0F, -11.0F, -33.0F, 12.0F, 4.0F, 1.0F)
            .texOffs(78, 239)
            .addBox(7.0F, -12.0F, -33.0F, 5.0F, 4.0F, 1.0F)
            .texOffs(90, 239)
            .addBox(-12.0F, -12.0F, -33.0F, 5.0F, 4.0F, 1.0F)
            .texOffs(214, 239)
            .addBox(-4.0F, -6.0F, -34.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(0, 232)
            .addBox(-12.0F, -14.0F, -14.0F, 24.0F, 3.0F, 4.0F)
            .texOffs(98, 106)
            .addBox(12.0F, -14.0F, -14.0F, 2.0F, 9.0F, 16.0F)
            .texOffs(134, 106)
            .addBox(-14.0F, -14.0F, -14.0F, 2.0F, 9.0F, 16.0F)
            .texOffs(52, 153)
            .addBox(12.0F, -14.0F, 4.0F, 2.0F, 9.0F, 9.0F)
            .texOffs(74, 153)
            .addBox(-14.0F, -14.0F, 4.0F, 2.0F, 9.0F, 9.0F)
            .texOffs(248, 201)
            .addBox(12.0F, -14.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(0, 213)
            .addBox(-14.0F, -14.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(162, 153)
            .addBox(12.0F, -14.0F, 13.0F, 2.0F, 4.0F, 12.0F)
            .texOffs(190, 153)
            .addBox(-14.0F, -14.0F, 13.0F, 2.0F, 4.0F, 12.0F)
            .texOffs(144, 213)
            .addBox(12.0F, -10.0F, 25.0F, 2.0F, 5.0F, 5.0F)
            .texOffs(158, 213)
            .addBox(-14.0F, -10.0F, 25.0F, 2.0F, 5.0F, 5.0F)
            .texOffs(172, 213)
            .addBox(12.0F, -14.0F, 25.0F, 2.0F, 4.0F, 5.0F)
            .texOffs(186, 213)
            .addBox(-14.0F, -14.0F, 25.0F, 2.0F, 4.0F, 5.0F)
            .texOffs(8, 213)
            .addBox(12.0F, -23.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(16, 213)
            .addBox(-14.0F, -23.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(40, 201)
            .addBox(12.0F, -23.0F, 17.0F, 2.0F, 9.0F, 3.0F)
            .texOffs(50, 201)
            .addBox(-14.0F, -23.0F, 17.0F, 2.0F, 9.0F, 3.0F)
            .texOffs(200, 213)
            .addBox(12.0F, -20.0F, 20.0F, 2.0F, 6.0F, 3.0F)
            .texOffs(210, 213)
            .addBox(-14.0F, -20.0F, 20.0F, 2.0F, 6.0F, 3.0F)
            .texOffs(166, 232)
            .addBox(12.0F, -17.0F, 23.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(176, 232)
            .addBox(-14.0F, -17.0F, 23.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(132, 63)
            .addBox(12.0F, -24.0F, -2.0F, 2.0F, 2.0F, 25.0F)
            .texOffs(186, 63)
            .addBox(-14.0F, -24.0F, -2.0F, 2.0F, 2.0F, 25.0F)
            .texOffs(138, 239)
            .addBox(14.0F, -12.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(148, 239)
            .addBox(-15.0F, -12.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(158, 239)
            .addBox(14.0F, -12.0F, 8.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(168, 239)
            .addBox(-15.0F, -12.0F, 8.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(28, 244)
            .addBox(14.0F, -15.0F, -10.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(34, 244)
            .addBox(-15.0F, -15.0F, -10.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(62, 224)
            .addBox(15.0F, -17.0F, -11.0F, 2.0F, 4.0F, 4.0F)
            .texOffs(74, 224)
            .addBox(-17.0F, -17.0F, -11.0F, 2.0F, 4.0F, 4.0F)
            .texOffs(0, 106)
            .addBox(-12.0F, -24.0F, -2.0F, 24.0F, 1.0F, 25.0F)
            .texOffs(0, 173)
            .addBox(-12.0F, -15.0F, 25.0F, 24.0F, 9.0F, 5.0F)
            .texOffs(186, 232)
            .addBox(-12.0F, -16.0F, 24.0F, 24.0F, 1.0F, 4.0F)
            .texOffs(56, 232)
            .addBox(6.0F, -14.0F, 30.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(70, 232)
            .addBox(-12.0F, -14.0F, 30.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(232, 239)
            .addBox(-4.0F, -10.0F, 30.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(98, 224)
            .addBox(-13.0F, -7.0F, 29.0F, 26.0F, 3.0F, 4.0F)
            .texOffs(0, 239)
            .addBox(-11.0F, -25.0F, 22.0F, 22.0F, 1.0F, 4.0F)
            .texOffs(158, 224)
            .addBox(-12.0F, -6.0F, 25.0F, 24.0F, 2.0F, 5.0F)
            .texOffs(0, 63)
            .addBox(-12.0F, -5.0F, -14.0F, 24.0F, 1.0F, 42.0F)
            .texOffs(116, 187)
            .addBox(-12.0F, -6.0F, 19.0F, 24.0F, 1.0F, 11.0F)
            .texOffs(0, 224)
            .addBox(-12.0F, -15.0F, 19.0F, 24.0F, 1.0F, 7.0F)
            .texOffs(60, 201)
            .addBox(-12.0F, -12.0F, -10.0F, 24.0F, 4.0F, 7.0F)
            .texOffs(90, 187)
            .addBox(-2.0F, -9.0F, -3.0F, 4.0F, 4.0F, 9.0F)
            .texOffs(80, 213)
            .addBox(2.0F, -7.0F, -2.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(0, 201)
            .addBox(2.0F, -17.0F, 6.0F, 8.0F, 10.0F, 2.0F)
            .texOffs(142, 232)
            .addBox(4.0F, -21.0F, 6.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(112, 213)
            .addBox(-10.0F, -7.0F, -2.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(20, 201)
            .addBox(-10.0F, -17.0F, 6.0F, 8.0F, 10.0F, 2.0F)
            .texOffs(154, 232)
            .addBox(-8.0F, -21.0F, 6.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(24, 213)
            .addBox(-10.0F, -7.0F, 9.0F, 20.0F, 2.0F, 8.0F)
            .texOffs(172, 201)
            .addBox(-10.0F, -16.0F, 17.0F, 20.0F, 9.0F, 2.0F)
            .texOffs(102, 239)
            .addBox(-8.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .texOffs(114, 239)
            .addBox(-2.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .texOffs(126, 239)
            .addBox(4.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .texOffs(198, 239)
            .addBox(-3.0F, -22.0F, -2.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(188, 239)
            .addBox(5.0F, -10.0F, -6.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(40, 244)
            .addBox(1.0F, -11.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(46, 244)
            .addBox(-3.0F, -11.0F, -4.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(11.5F, -5.0F, 19.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(58, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(76, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(94, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(112, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(11.5F, -5.0F, -20.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(130, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(148, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(166, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(184, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-11.5F, -5.0F, 19.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(202, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(220, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(238, 173).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(0, 187).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-11.5F, -5.0F, -20.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(18, 187).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(36, 187).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(54, 187).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(72, 187).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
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
            .texOffs(96, 153)
            .addBox(12.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F)
            .texOffs(104, 153)
            .addBox(-14.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -14.0F, -12.0F, -0.927F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(6.0F, -11.5F, -3.0F, -0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(0, 244)
            .addBox(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(16, 244)
            .addBox(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(86, 224)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(92, 224)
            .addBox(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(178, 239)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(0, 153)
            .addBox(12.0F, -22.0F, -10.0F, 1.0F, 8.0F, 12.0F)
            .texOffs(26, 153)
            .addBox(-13.0F, -22.0F, -10.0F, 1.0F, 8.0F, 12.0F)
            .texOffs(196, 132)
            .addBox(12.0F, -22.0F, 4.0F, 1.0F, 8.0F, 13.0F)
            .texOffs(224, 132)
            .addBox(-13.0F, -22.0F, 4.0F, 1.0F, 8.0F, 13.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(112, 153).addBox(-12.0F, -15.0F, -0.5F, 24.0F, 15.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -14.0F, -12.0F, -0.927F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_glass = p_glass.addOrReplaceChild(
         "rear_glass",
         CubeListBuilder.create().texOffs(122, 201).addBox(-12.0F, -10.0F, -0.5F, 24.0F, 10.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -15.0F, 26.0F, 0.644F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 256, 256);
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

   public void setupAnim(FurdNoFiestaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
