package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DeliveryTruckEntity;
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

public class DeliveryTruckModel extends EntityModel<DeliveryTruckEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "delivery_truck"), "main");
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

   public DeliveryTruckModel(ModelPart root) {
      this.root = root;
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.steerL = this.body.m_171324_("steer_l");
      this.steerR = this.body.m_171324_("steer_r");
      this.wheelFl = this.steerL.m_171324_("wheel_fl");
      this.wheelFr = this.steerR.m_171324_("wheel_fr");
      this.wheelRl = this.body.m_171324_("wheel_rl");
      this.wheelRr = this.body.m_171324_("wheel_rr");
      this.steeringWheel = this.body.m_171324_("steering_tilt").m_171324_("steering_wheel");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(52, 98)
            .m_171481_(-9.0F, -11.0F, 36.0F, 18.0F, 3.0F, 30.0F)
            .m_171514_(148, 98)
            .m_171481_(-9.0F, -11.0F, 6.0F, 18.0F, 3.0F, 30.0F)
            .m_171514_(0, 136)
            .m_171481_(-9.0F, -11.0F, -24.0F, 18.0F, 3.0F, 30.0F)
            .m_171514_(152, 217)
            .m_171481_(-10.0F, -11.0F, -27.0F, 20.0F, 5.0F, 13.0F)
            .m_171514_(80, 217)
            .m_171481_(10.0F, -11.0F, 10.0F, 4.0F, 5.0F, 14.0F)
            .m_171514_(116, 217)
            .m_171481_(-14.0F, -11.0F, 10.0F, 4.0F, 5.0F, 14.0F)
            .m_171514_(238, 278)
            .m_171481_(12.0F, -9.0F, 47.0F, 2.0F, 6.0F, 1.0F)
            .m_171514_(244, 278)
            .m_171481_(-14.0F, -9.0F, 47.0F, 2.0F, 6.0F, 1.0F)
            .m_171514_(0, 0)
            .m_171481_(-15.0F, -43.0F, 4.0F, 30.0F, 34.0F, 64.0F)
            .m_171514_(108, 278)
            .m_171481_(-15.0F, -12.0F, 68.0F, 30.0F, 4.0F, 3.0F)
            .m_171514_(88, 278)
            .m_171481_(11.0F, -21.0F, 68.0F, 4.0F, 7.0F, 1.0F)
            .m_171514_(98, 278)
            .m_171481_(-15.0F, -21.0F, 68.0F, 4.0F, 7.0F, 1.0F)
            .m_171514_(82, 293)
            .m_171481_(12.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .m_171514_(88, 293)
            .m_171481_(-14.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .m_171514_(94, 293)
            .m_171481_(-1.0F, -42.0F, 4.0F, 2.0F, 1.0F, 1.0F)
            .m_171514_(0, 169)
            .m_171481_(-14.0F, -12.0F, -24.0F, 28.0F, 2.0F, 26.0F)
            .m_171514_(188, 0)
            .m_171481_(12.0F, -25.0F, -22.0F, 2.0F, 14.0F, 24.0F)
            .m_171514_(0, 98)
            .m_171481_(-14.0F, -25.0F, -22.0F, 2.0F, 14.0F, 24.0F)
            .m_171514_(64, 237)
            .m_171481_(14.0F, -10.0F, -20.0F, 3.0F, 1.0F, 16.0F)
            .m_171514_(102, 237)
            .m_171481_(-17.0F, -10.0F, -20.0F, 3.0F, 1.0F, 16.0F)
            .m_171514_(16, 287)
            .m_171481_(14.0F, -22.0F, -20.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(28, 287)
            .m_171481_(-15.0F, -22.0F, -20.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(184, 169)
            .m_171481_(-14.0F, -34.0F, 0.0F, 28.0F, 22.0F, 2.0F)
            .m_171514_(140, 237)
            .m_171481_(-12.0F, -23.0F, -22.0F, 24.0F, 11.0F, 5.0F)
            .m_171514_(198, 237)
            .m_171481_(-2.0F, -16.0F, -14.0F, 4.0F, 4.0F, 11.0F)
            .m_171514_(64, 287)
            .m_171481_(-1.0F, -20.0F, -12.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(76, 268)
            .m_171481_(3.0F, -14.0F, -13.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(0, 255)
            .m_171481_(3.0F, -25.0F, -5.0F, 8.0F, 11.0F, 2.0F)
            .m_171514_(40, 287)
            .m_171481_(5.0F, -29.0F, -5.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(108, 268)
            .m_171481_(-11.0F, -14.0F, -13.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(20, 255)
            .m_171481_(-11.0F, -25.0F, -5.0F, 8.0F, 11.0F, 2.0F)
            .m_171514_(52, 287)
            .m_171481_(-9.0F, -29.0F, -5.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(226, 278)
            .m_171481_(6.0F, -18.0F, -20.0F, 2.0F, 3.0F, 4.0F)
            .m_171514_(38, 293)
            .m_171481_(1.0F, -21.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(44, 293)
            .m_171481_(-3.0F, -21.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(0, 237)
            .m_171481_(-14.0F, -25.0F, -26.0F, 28.0F, 14.0F, 4.0F)
            .m_171514_(42, 268)
            .m_171481_(-8.0F, -22.0F, -27.0F, 16.0F, 9.0F, 1.0F)
            .m_171514_(64, 278)
            .m_171481_(9.0F, -21.0F, -27.0F, 5.0F, 7.0F, 1.0F)
            .m_171514_(76, 278)
            .m_171481_(-14.0F, -21.0F, -27.0F, 5.0F, 7.0F, 1.0F)
            .m_171514_(152, 268)
            .m_171481_(-15.0F, -13.0F, -30.0F, 30.0F, 5.0F, 4.0F)
            .m_171514_(174, 278)
            .m_171481_(-11.0F, -8.0F, -28.0F, 22.0F, 3.0F, 4.0F)
            .m_171514_(22, 293)
            .m_171481_(5.0F, -11.0F, -31.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(30, 293)
            .m_171481_(-8.0F, -11.0F, -31.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(144, 287)
            .m_171481_(-4.0F, -12.0F, -31.0F, 8.0F, 3.0F, 1.0F)
            .m_171514_(104, 136)
            .m_171481_(-14.0F, -36.0F, -26.0F, 28.0F, 2.0F, 28.0F)
            .m_171514_(40, 255)
            .m_171481_(12.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(52, 255)
            .m_171481_(-14.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(64, 255)
            .m_171481_(12.0F, -34.0F, -2.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(76, 255)
            .m_171481_(-14.0F, -34.0F, -2.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(88, 255)
            .m_171481_(10.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(100, 255)
            .m_171481_(-12.0F, -34.0F, -24.0F, 2.0F, 9.0F, 4.0F)
            .m_171514_(66, 293)
            .m_171481_(14.0F, -29.0F, -21.0F, 3.0F, 1.0F, 1.0F)
            .m_171514_(74, 293)
            .m_171481_(-17.0F, -29.0F, -21.0F, 3.0F, 1.0F, 1.0F)
            .m_171514_(228, 237)
            .m_171481_(17.0F, -32.0F, -22.0F, 2.0F, 10.0F, 4.0F)
            .m_171514_(240, 237)
            .m_171481_(-19.0F, -32.0F, -22.0F, 2.0F, 10.0F, 4.0F)
            .m_171514_(112, 255)
            .m_171481_(-13.0F, -38.0F, -6.0F, 26.0F, 2.0F, 10.0F)
            .m_171514_(0, 278)
            .m_171481_(-13.0F, -41.0F, -2.0F, 26.0F, 3.0F, 6.0F)
            .m_171514_(72, 287)
            .m_171481_(-13.0F, -43.0F, 1.0F, 26.0F, 2.0F, 3.0F)
            .m_171514_(96, 136)
            .m_171481_(-14.0F, -42.0F, 2.0F, 2.0F, 30.0F, 2.0F)
            .m_171514_(0, 287)
            .m_171481_(-15.0F, -44.0F, 1.0F, 4.0F, 2.0F, 4.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171423_(13.0F, -7.5F, 36.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(0, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(20, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(40, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(60, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(13.0F, -7.5F, -17.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(80, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(100, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(120, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(140, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171423_(-13.0F, -7.5F, 36.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(160, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(180, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(200, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(220, 197).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-13.0F, -7.5F, -17.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(0, 217).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(20, 217).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(40, 217).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(60, 217).m_171481_(-2.5F, -7.5F, -2.5F, 5.0F, 15.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(7.0F, -20.5F, -14.5F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(218, 287)
            .m_171481_(-4.0F, -5.0F, -1.0F, 9.0F, 1.0F, 2.0F)
            .m_171514_(0, 293)
            .m_171481_(-4.0F, 4.0F, -1.0F, 9.0F, 1.0F, 2.0F)
            .m_171514_(140, 268)
            .m_171481_(4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .m_171514_(146, 268)
            .m_171481_(-4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .m_171514_(130, 287)
            .m_171481_(-2.0F, -2.0F, -1.0F, 5.0F, 3.0F, 2.0F)
            .m_171514_(50, 293)
            .m_171481_(-3.0F, -1.0F, -1.0F, 7.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.m_171599_(
         "ws_frame",
         CubeListBuilder.m_171558_()
            .m_171514_(184, 255)
            .m_171481_(12.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(192, 255)
            .m_171481_(-14.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(162, 287)
            .m_171481_(-13.0F, -10.0F, -1.0F, 26.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, -25.0F, -24.0F, -0.209F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(108, 169)
            .m_171481_(13.0F, -34.0F, -20.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(146, 169)
            .m_171481_(-14.0F, -34.0F, -20.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(0, 268)
            .m_171481_(-10.0F, -33.0F, 1.0F, 20.0F, 9.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_().m_171514_(200, 255).m_171481_(-12.0F, -9.0F, -0.5F, 24.0F, 9.0F, 1.0F),
         PartPose.m_171423_(0.0F, -25.0F, -24.0F, -0.209F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 256, 320);
   }

   public void pose(float wheelRot, float steerRot) {
      this.wheelFl.f_104203_ = wheelRot;
      this.wheelFr.f_104203_ = wheelRot;
      this.wheelRl.f_104203_ = wheelRot;
      this.wheelRr.f_104203_ = wheelRot;
      this.steerL.f_104204_ = steerRot;
      this.steerR.f_104204_ = steerRot;
      this.steeringWheel.f_104205_ = -steerRot * 2.5F;
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(DeliveryTruckEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
