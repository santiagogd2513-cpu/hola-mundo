package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.PickupEntity;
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

public class PickupModel extends EntityModel<PickupEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "ford_f150"), "main");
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

   public PickupModel(ModelPart root) {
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
            .texOffs(80, 90)
            .addBox(-9.0F, -15.0F, -35.0F, 18.0F, 9.0F, 22.0F)
            .texOffs(0, 0)
            .addBox(-9.0F, -10.0F, -13.0F, 18.0F, 4.0F, 47.0F)
            .texOffs(154, 235)
            .addBox(5.0F, -9.0F, 21.0F, 4.0F, 3.0F, 10.0F)
            .texOffs(206, 274)
            .addBox(6.0F, -9.0F, 31.0F, 2.0F, 2.0F, 6.0F)
            .texOffs(108, 153)
            .addBox(-12.0F, -12.0F, 13.0F, 24.0F, 2.0F, 21.0F)
            .texOffs(160, 90)
            .addBox(12.0F, -22.0F, 11.0F, 2.0F, 7.0F, 24.0F)
            .texOffs(0, 122)
            .addBox(-14.0F, -22.0F, 11.0F, 2.0F, 7.0F, 24.0F)
            .texOffs(80, 251)
            .addBox(12.0F, -15.0F, 11.0F, 2.0F, 8.0F, 4.0F)
            .texOffs(92, 251)
            .addBox(-14.0F, -15.0F, 11.0F, 2.0F, 8.0F, 4.0F)
            .texOffs(104, 251)
            .addBox(12.0F, -15.0F, 31.0F, 2.0F, 8.0F, 4.0F)
            .texOffs(116, 251)
            .addBox(-14.0F, -15.0F, 31.0F, 2.0F, 8.0F, 4.0F)
            .texOffs(0, 153)
            .addBox(11.0F, -23.0F, 11.0F, 3.0F, 1.0F, 24.0F)
            .texOffs(54, 153)
            .addBox(-14.0F, -23.0F, 11.0F, 3.0F, 1.0F, 24.0F)
            .texOffs(112, 218)
            .addBox(9.0F, -15.0F, 16.0F, 3.0F, 3.0F, 14.0F)
            .texOffs(146, 218)
            .addBox(-12.0F, -15.0F, 16.0F, 3.0F, 3.0F, 14.0F)
            .texOffs(0, 251)
            .addBox(-12.0F, -22.0F, 11.0F, 24.0F, 10.0F, 2.0F)
            .texOffs(180, 218)
            .addBox(-12.0F, -22.0F, 33.0F, 24.0F, 14.0F, 2.0F)
            .texOffs(184, 284)
            .addBox(-14.0F, -10.0F, 35.0F, 28.0F, 3.0F, 3.0F)
            .texOffs(0, 284)
            .addBox(11.0F, -21.0F, 35.0F, 3.0F, 7.0F, 1.0F)
            .texOffs(8, 284)
            .addBox(-14.0F, -21.0F, 35.0F, 3.0F, 7.0F, 1.0F)
            .texOffs(152, 122)
            .addBox(-12.0F, -10.0F, -13.0F, 24.0F, 2.0F, 24.0F)
            .texOffs(0, 51)
            .addBox(12.0F, -22.0F, -13.0F, 2.0F, 15.0F, 24.0F)
            .texOffs(52, 51)
            .addBox(-14.0F, -22.0F, -13.0F, 2.0F, 15.0F, 24.0F)
            .texOffs(198, 153)
            .addBox(14.0F, -9.0F, -11.0F, 2.0F, 1.0F, 20.0F)
            .texOffs(0, 178)
            .addBox(-16.0F, -9.0F, -11.0F, 2.0F, 1.0F, 20.0F)
            .texOffs(110, 292)
            .addBox(14.0F, -19.0F, -7.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(120, 292)
            .addBox(-15.0F, -19.0F, -7.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(130, 292)
            .addBox(14.0F, -19.0F, 3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(140, 292)
            .addBox(-15.0F, -19.0F, 3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(74, 235)
            .addBox(-12.0F, -22.0F, 9.0F, 24.0F, 12.0F, 2.0F)
            .texOffs(18, 235)
            .addBox(-12.0F, -21.0F, -13.0F, 24.0F, 11.0F, 4.0F)
            .texOffs(126, 235)
            .addBox(-2.0F, -14.0F, -7.0F, 4.0F, 4.0F, 10.0F)
            .texOffs(170, 292)
            .addBox(-1.0F, -17.0F, -4.0F, 2.0F, 3.0F, 2.0F)
            .texOffs(134, 263)
            .addBox(2.7F, -12.0F, -8.8F, 8.0F, 2.0F, 8.0F)
            .texOffs(194, 251)
            .addBox(2.7F, -21.0F, -0.8F, 8.0F, 9.0F, 2.0F)
            .texOffs(46, 292)
            .addBox(4.7F, -25.0F, -0.8F, 4.0F, 4.0F, 2.0F)
            .texOffs(166, 263)
            .addBox(-10.7F, -12.0F, -8.8F, 8.0F, 2.0F, 8.0F)
            .texOffs(214, 251)
            .addBox(-10.7F, -21.0F, -0.8F, 8.0F, 9.0F, 2.0F)
            .texOffs(58, 292)
            .addBox(-8.7F, -25.0F, -0.8F, 4.0F, 4.0F, 2.0F)
            .texOffs(150, 274)
            .addBox(-11.0F, -12.0F, 1.0F, 22.0F, 2.0F, 6.0F)
            .texOffs(18, 263)
            .addBox(-11.0F, -20.0F, 7.0F, 22.0F, 8.0F, 2.0F)
            .texOffs(160, 292)
            .addBox(5.7F, -16.0F, -12.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(94, 298)
            .addBox(1.0F, -20.0F, -9.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(100, 298)
            .addBox(-3.0F, -20.0F, -9.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(52, 122)
            .addBox(-14.0F, -22.0F, -35.0F, 28.0F, 7.0F, 22.0F)
            .texOffs(0, 218)
            .addBox(-8.0F, -23.0F, -31.0F, 16.0F, 1.0F, 16.0F)
            .texOffs(52, 251)
            .addBox(11.0F, -15.0F, -35.0F, 3.0F, 8.0F, 4.0F)
            .texOffs(66, 251)
            .addBox(-14.0F, -15.0F, -35.0F, 3.0F, 8.0F, 4.0F)
            .texOffs(90, 284)
            .addBox(-9.0F, -21.0F, -36.0F, 18.0F, 6.0F, 1.0F)
            .texOffs(70, 292)
            .addBox(9.0F, -21.0F, -36.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(82, 292)
            .addBox(-14.0F, -21.0F, -36.0F, 5.0F, 5.0F, 1.0F)
            .texOffs(28, 284)
            .addBox(-14.0F, -13.0F, -38.0F, 28.0F, 4.0F, 3.0F)
            .texOffs(0, 292)
            .addBox(-10.0F, -9.0F, -37.0F, 20.0F, 3.0F, 3.0F)
            .texOffs(78, 298)
            .addBox(5.0F, -9.0F, -38.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(86, 298)
            .addBox(-8.0F, -9.0F, -38.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(44, 178)
            .addBox(-14.0F, -32.0F, -7.0F, 28.0F, 2.0F, 18.0F)
            .texOffs(218, 263)
            .addBox(12.0F, -30.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(226, 263)
            .addBox(-14.0F, -30.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(234, 263)
            .addBox(12.0F, -30.0F, 9.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(242, 263)
            .addBox(-14.0F, -30.0F, 9.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(0, 274)
            .addBox(10.0F, -30.0F, 9.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(8, 274)
            .addBox(-12.0F, -30.0F, 9.0F, 2.0F, 8.0F, 2.0F)
            .texOffs(164, 301)
            .addBox(14.0F, -25.0F, -11.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(170, 301)
            .addBox(-16.0F, -25.0F, -11.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(144, 284)
            .addBox(15.0F, -27.0F, -12.0F, 3.0F, 4.0F, 3.0F)
            .texOffs(156, 284)
            .addBox(-18.0F, -27.0F, -12.0F, 3.0F, 4.0F, 3.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offsetAndRotation(12.0F, -7.0F, 23.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(136, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(156, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(176, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(196, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(12.0F, -7.0F, -23.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(216, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(236, 178).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(0, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(20, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offsetAndRotation(-12.0F, -7.0F, 23.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(40, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(60, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(80, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(100, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-12.0F, -7.0F, -23.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(120, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(140, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(160, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(180, 199).addBox(-2.5F, -7.0F, -2.5F, 5.0F, 14.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(6.7F, -17.5F, -8.2F, -0.436F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(42, 298)
            .addBox(-3.0F, -4.0F, -1.0F, 7.0F, 1.0F, 2.0F)
            .texOffs(60, 298)
            .addBox(-3.0F, 3.0F, -1.0F, 7.0F, 1.0F, 2.0F)
            .texOffs(16, 284)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(22, 284)
            .addBox(-3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(150, 292)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(152, 301)
            .addBox(-2.0F, -1.0F, -1.0F, 5.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(128, 251)
            .addBox(12.0F, -10.2F, -1.0F, 2.0F, 10.0F, 2.0F)
            .texOffs(136, 251)
            .addBox(-14.0F, -10.2F, -1.0F, 2.0F, 10.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -13.0F, -0.698F, 0.0F, 0.0F)
      );
      PartDefinition p_siren_btn = p_body.addOrReplaceChild(
         "siren_btn", CubeListBuilder.create().texOffs(106, 298).addBox(-7.0F, -20.0F, -9.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar = p_body.addOrReplaceChild(
         "bar",
         CubeListBuilder.create()
            .texOffs(16, 274)
            .addBox(-10.0F, -33.0F, -4.0F, 20.0F, 1.0F, 8.0F)
            .texOffs(198, 263)
            .addBox(-1.0F, -35.0F, -4.0F, 2.0F, 2.0F, 8.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_body.addOrReplaceChild(
         "bar_red", CubeListBuilder.create().texOffs(66, 263).addBox(1.0F, -35.0F, -4.0F, 9.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_body.addOrReplaceChild(
         "bar_blue", CubeListBuilder.create().texOffs(100, 263).addBox(-10.0F, -35.0F, -4.0F, 9.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.addOrReplaceChild(
         "police",
         CubeListBuilder.create()
            .texOffs(138, 274)
            .addBox(8.0F, -21.0F, -39.0F, 2.0F, 8.0F, 1.0F)
            .texOffs(144, 274)
            .addBox(-10.0F, -21.0F, -39.0F, 2.0F, 8.0F, 1.0F)
            .texOffs(194, 292)
            .addBox(-10.0F, -21.0F, -39.0F, 20.0F, 2.0F, 1.0F)
            .texOffs(0, 298)
            .addBox(-10.0F, -15.0F, -39.0F, 20.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_delivery = p_body.addOrReplaceChild(
         "delivery",
         CubeListBuilder.create()
            .texOffs(130, 0)
            .addBox(-13.0F, -34.0F, 12.0F, 26.0F, 22.0F, 25.0F)
            .texOffs(178, 292)
            .addBox(10.0F, -18.0F, 37.0F, 3.0F, 3.0F, 1.0F)
            .texOffs(186, 292)
            .addBox(-13.0F, -18.0F, 37.0F, 3.0F, 3.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_construction = p_body.addOrReplaceChild(
         "construction",
         CubeListBuilder.create()
            .texOffs(94, 292)
            .addBox(-2.0F, -33.0F, -2.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(128, 284)
            .addBox(-2.0F, -36.0F, -2.0F, 4.0F, 3.0F, 4.0F)
            .texOffs(114, 274)
            .addBox(8.0F, -18.0F, 30.0F, 3.0F, 6.0F, 3.0F)
            .texOffs(126, 274)
            .addBox(-11.0F, -18.0F, 30.0F, 3.0F, 6.0F, 3.0F)
            .texOffs(64, 218)
            .addBox(-6.0F, -17.0F, 16.0F, 12.0F, 5.0F, 12.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_fire = p_body.addOrReplaceChild(
         "fire",
         CubeListBuilder.create()
            .texOffs(0, 90)
            .addBox(-11.0F, -26.0F, 14.0F, 22.0F, 14.0F, 18.0F)
            .texOffs(104, 51)
            .addBox(10.0F, -33.0F, -7.0F, 1.0F, 1.0F, 37.0F)
            .texOffs(180, 51)
            .addBox(-11.0F, -33.0F, -7.0F, 1.0F, 1.0F, 37.0F)
            .texOffs(168, 284)
            .addBox(10.0F, -32.0F, 29.0F, 1.0F, 6.0F, 1.0F)
            .texOffs(172, 284)
            .addBox(-11.0F, -32.0F, 29.0F, 1.0F, 6.0F, 1.0F)
            .texOffs(176, 284)
            .addBox(10.0F, -32.0F, 14.0F, 1.0F, 6.0F, 1.0F)
            .texOffs(180, 284)
            .addBox(-11.0F, -32.0F, 14.0F, 1.0F, 6.0F, 1.0F)
            .texOffs(112, 298)
            .addBox(-9.0F, -33.0F, 27.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(150, 298)
            .addBox(-9.0F, -33.0F, 23.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(188, 298)
            .addBox(-9.0F, -33.0F, 19.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(0, 301)
            .addBox(-9.0F, -33.0F, 15.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(38, 301)
            .addBox(-9.0F, -33.0F, 11.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(76, 301)
            .addBox(-9.0F, -33.0F, 7.0F, 18.0F, 1.0F, 1.0F)
            .texOffs(114, 301)
            .addBox(-9.0F, -33.0F, -6.0F, 18.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(182, 235)
            .addBox(13.0F, -25.0F, -11.0F, 1.0F, 3.0F, 10.0F)
            .texOffs(204, 235)
            .addBox(-14.0F, -25.0F, -11.0F, 1.0F, 3.0F, 10.0F)
            .texOffs(234, 251)
            .addBox(13.0F, -28.0F, -9.0F, 1.0F, 3.0F, 8.0F)
            .texOffs(0, 263)
            .addBox(-14.0F, -28.0F, -9.0F, 1.0F, 3.0F, 8.0F)
            .texOffs(222, 274)
            .addBox(13.0F, -30.0F, -7.0F, 1.0F, 2.0F, 6.0F)
            .texOffs(236, 274)
            .addBox(-14.0F, -30.0F, -7.0F, 1.0F, 2.0F, 6.0F)
            .texOffs(232, 218)
            .addBox(13.0F, -30.0F, 1.0F, 1.0F, 8.0F, 8.0F)
            .texOffs(0, 235)
            .addBox(-14.0F, -30.0F, 1.0F, 1.0F, 8.0F, 8.0F)
            .texOffs(72, 274)
            .addBox(-10.0F, -30.0F, 10.0F, 20.0F, 8.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(144, 251).addBox(-12.0F, -10.2F, -0.5F, 24.0F, 10.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -13.0F, -0.698F, 0.0F, 0.0F)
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

   public void setupAnim(PickupEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
