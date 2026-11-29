package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ToyotaHiluEntity;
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

public class ToyotaHiluModel extends EntityModel<ToyotaHiluEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "toyota_hilu"), "main");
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

   public ToyotaHiluModel(ModelPart root) {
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
            .addBox(-12.0F, -5.0F, -40.0F, 24.0F, 2.0F, 82.0F)
            .texOffs(268, 120)
            .addBox(8.0F, -20.0F, -33.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(300, 120)
            .addBox(-10.0F, -20.0F, -33.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(332, 120)
            .addBox(8.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(0, 151)
            .addBox(-10.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .texOffs(168, 180)
            .addBox(-12.0F, -19.0F, -40.0F, 24.0F, 11.0F, 7.0F)
            .texOffs(88, 180)
            .addBox(-12.0F, -22.0F, -40.0F, 24.0F, 3.0F, 16.0F)
            .texOffs(288, 230)
            .addBox(-12.0F, -22.0F, -24.0F, 24.0F, 3.0F, 4.0F)
            .texOffs(264, 84)
            .addBox(12.0F, -22.0F, -40.0F, 3.0F, 10.0F, 21.0F)
            .texOffs(312, 84)
            .addBox(-15.0F, -22.0F, -40.0F, 3.0F, 10.0F, 21.0F)
            .texOffs(206, 218)
            .addBox(12.0F, -12.0F, -40.0F, 3.0F, 4.0F, 7.0F)
            .texOffs(226, 218)
            .addBox(-15.0F, -12.0F, -40.0F, 3.0F, 4.0F, 7.0F)
            .texOffs(132, 218)
            .addBox(-15.0F, -8.0F, -43.0F, 30.0F, 4.0F, 7.0F)
            .texOffs(218, 230)
            .addBox(-9.0F, -18.0F, -41.0F, 18.0F, 7.0F, 1.0F)
            .texOffs(112, 240)
            .addBox(9.0F, -19.0F, -41.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(122, 240)
            .addBox(-13.0F, -19.0F, -41.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(246, 240)
            .addBox(-4.0F, -6.0F, -44.0F, 8.0F, 2.0F, 1.0F)
            .texOffs(0, 120)
            .addBox(13.0F, -17.0F, -18.0F, 2.0F, 11.0F, 20.0F)
            .texOffs(44, 120)
            .addBox(-15.0F, -17.0F, -18.0F, 2.0F, 11.0F, 20.0F)
            .texOffs(188, 151)
            .addBox(13.0F, -17.0F, 4.0F, 2.0F, 11.0F, 14.0F)
            .texOffs(220, 151)
            .addBox(-15.0F, -17.0F, 4.0F, 2.0F, 11.0F, 14.0F)
            .texOffs(312, 201)
            .addBox(13.0F, -17.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .texOffs(320, 201)
            .addBox(-15.0F, -17.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .texOffs(328, 201)
            .addBox(13.0F, -28.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .texOffs(336, 201)
            .addBox(-15.0F, -28.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .texOffs(230, 180)
            .addBox(13.0F, -28.0F, 18.0F, 2.0F, 16.0F, 2.0F)
            .texOffs(238, 180)
            .addBox(-15.0F, -28.0F, 18.0F, 2.0F, 16.0F, 2.0F)
            .texOffs(0, 84)
            .addBox(13.0F, -30.0F, -14.0F, 2.0F, 2.0F, 34.0F)
            .texOffs(72, 84)
            .addBox(-15.0F, -30.0F, -14.0F, 2.0F, 2.0F, 34.0F)
            .texOffs(152, 240)
            .addBox(15.0F, -13.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(162, 240)
            .addBox(-16.0F, -13.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(172, 240)
            .addBox(15.0F, -13.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(182, 240)
            .addBox(-16.0F, -13.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .texOffs(292, 240)
            .addBox(13.0F, -23.0F, -19.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(300, 240)
            .addBox(-15.0F, -23.0F, -19.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(256, 230)
            .addBox(15.0F, -25.0F, -19.0F, 2.0F, 5.0F, 3.0F)
            .texOffs(266, 230)
            .addBox(-17.0F, -25.0F, -19.0F, 2.0F, 5.0F, 3.0F)
            .texOffs(144, 84)
            .addBox(-13.0F, -30.0F, -14.0F, 26.0F, 1.0F, 34.0F)
            .texOffs(180, 120)
            .addBox(13.0F, -21.0F, 20.0F, 2.0F, 9.0F, 20.0F)
            .texOffs(224, 120)
            .addBox(-15.0F, -21.0F, 20.0F, 2.0F, 9.0F, 20.0F)
            .texOffs(32, 151)
            .addBox(12.0F, -21.0F, 20.0F, 1.0F, 8.0F, 20.0F)
            .texOffs(74, 151)
            .addBox(-13.0F, -21.0F, 20.0F, 1.0F, 8.0F, 20.0F)
            .texOffs(0, 180)
            .addBox(-12.0F, -13.0F, 20.0F, 24.0F, 1.0F, 20.0F)
            .texOffs(0, 230)
            .addBox(-12.0F, -21.0F, 20.0F, 24.0F, 8.0F, 2.0F)
            .texOffs(310, 218)
            .addBox(-13.0F, -21.0F, 40.0F, 26.0F, 8.0F, 2.0F)
            .texOffs(132, 240)
            .addBox(10.0F, -19.0F, 42.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(142, 240)
            .addBox(-14.0F, -19.0F, 42.0F, 4.0F, 5.0F, 1.0F)
            .texOffs(212, 240)
            .addBox(-4.0F, -12.0F, 42.0F, 8.0F, 3.0F, 1.0F)
            .texOffs(154, 230)
            .addBox(-14.0F, -11.0F, 41.0F, 28.0F, 5.0F, 4.0F)
            .texOffs(88, 120)
            .addBox(-12.0F, -12.0F, 20.0F, 24.0F, 7.0F, 22.0F)
            .texOffs(212, 0)
            .addBox(-12.0F, -5.0F, -20.0F, 24.0F, 1.0F, 38.0F)
            .texOffs(0, 240)
            .addBox(-12.0F, -18.0F, 18.0F, 24.0F, 5.0F, 2.0F)
            .texOffs(0, 218)
            .addBox(-12.0F, -15.0F, -19.0F, 24.0F, 5.0F, 7.0F)
            .texOffs(246, 180)
            .addBox(-2.0F, -11.0F, -10.0F, 4.0F, 5.0F, 12.0F)
            .texOffs(90, 230)
            .addBox(2.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(220, 201)
            .addBox(2.0F, -20.0F, 0.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(52, 240)
            .addBox(4.0F, -24.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(122, 230)
            .addBox(-10.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(240, 201)
            .addBox(-10.0F, -20.0F, 0.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(64, 240)
            .addBox(-8.0F, -24.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(246, 218)
            .addBox(-12.0F, -8.0F, 6.0F, 24.0F, 2.0F, 8.0F)
            .texOffs(260, 201)
            .addBox(-12.0F, -19.0F, 16.0F, 24.0F, 11.0F, 2.0F)
            .texOffs(76, 240)
            .addBox(-8.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(88, 240)
            .addBox(-2.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(100, 240)
            .addBox(4.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(230, 240)
            .addBox(-3.0F, -27.0F, -12.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(202, 240)
            .addBox(5.0F, -14.0F, -13.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(308, 240)
            .addBox(1.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(314, 240)
            .addBox(-3.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(278, 180).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(298, 180).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(318, 180).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(338, 180).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(12.5F, -6.0F, -26.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(358, 180).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(0, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(20, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(40, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(60, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(80, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(100, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(120, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-12.5F, -6.0F, -26.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(140, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(160, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(180, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(200, 201).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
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
            .texOffs(116, 218)
            .addBox(13.0F, -10.0F, -1.0F, 2.0F, 10.0F, 2.0F)
            .texOffs(124, 218)
            .addBox(-15.0F, -10.0F, -1.0F, 2.0F, 10.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -20.0F, -0.852F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.addOrReplaceChild(
         "steering_tilt", CubeListBuilder.create(), PartPose.offsetAndRotation(6.0F, -16.0F, -11.0F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.addOrReplaceChild(
         "steering_wheel",
         CubeListBuilder.create()
            .texOffs(264, 240)
            .addBox(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .texOffs(280, 240)
            .addBox(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .texOffs(276, 230)
            .addBox(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(282, 230)
            .addBox(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(192, 240)
            .addBox(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(116, 151)
            .addBox(13.0F, -28.0F, -15.0F, 1.0F, 11.0F, 17.0F)
            .texOffs(152, 151)
            .addBox(-14.0F, -28.0F, -15.0F, 1.0F, 11.0F, 17.0F)
            .texOffs(252, 151)
            .addBox(13.0F, -28.0F, 4.0F, 1.0F, 11.0F, 14.0F)
            .texOffs(282, 151)
            .addBox(-14.0F, -28.0F, 4.0F, 1.0F, 11.0F, 14.0F)
            .texOffs(52, 230)
            .addBox(-9.0F, -27.0F, 18.0F, 18.0F, 9.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create().texOffs(62, 218).addBox(-13.0F, -10.8F, -0.5F, 26.0F, 11.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -20.0F, -0.852F, 0.0F, 0.0F)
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

   public void setupAnim(ToyotaHiluEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
