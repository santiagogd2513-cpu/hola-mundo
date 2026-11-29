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
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.steerL = this.body.m_171324_("steer_l");
      this.steerR = this.body.m_171324_("steer_r");
      this.wheelFl = this.steerL.m_171324_("wheel_fl");
      this.wheelFr = this.steerR.m_171324_("wheel_fr");
      this.wheelRl = this.body.m_171324_("wheel_rl");
      this.wheelRr = this.body.m_171324_("wheel_rr");
      this.steeringWheel = this.body.m_171324_("steering_tilt").m_171324_("steering_wheel");
      this.racing = this.body.m_171324_("racing");
      this.cop = this.body.m_171324_("cop");
      this.street = this.body.m_171324_("street");
      this.taxi = this.body.m_171324_("taxi");
      this.bar = this.body.m_171324_("bar");
      this.barRed = this.body.m_171324_("bar_red");
      this.barBlue = this.body.m_171324_("bar_blue");
      this.sirenBtn = this.body.m_171324_("siren_btn");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-9.0F, -5.0F, -31.0F, 18.0F, 2.0F, 64.0F)
            .m_171514_(164, 0)
            .m_171481_(-14.0F, -5.0F, -16.0F, 28.0F, 2.0F, 32.0F)
            .m_171514_(0, 207)
            .m_171481_(-15.0F, -4.0F, -38.0F, 30.0F, 2.0F, 7.0F)
            .m_171514_(172, 196)
            .m_171481_(-12.0F, -8.0F, 32.0F, 24.0F, 5.0F, 5.0F)
            .m_171514_(284, 0)
            .m_171481_(14.0F, -6.0F, -16.0F, 2.0F, 2.0F, 32.0F)
            .m_171514_(0, 66)
            .m_171481_(-16.0F, -6.0F, -16.0F, 2.0F, 2.0F, 32.0F)
            .m_171514_(204, 100)
            .m_171481_(8.0F, -15.0F, -29.0F, 2.0F, 11.0F, 13.0F)
            .m_171514_(234, 100)
            .m_171481_(-10.0F, -15.0F, -29.0F, 2.0F, 11.0F, 13.0F)
            .m_171514_(144, 100)
            .m_171481_(7.0F, -17.0F, 16.0F, 2.0F, 13.0F, 13.0F)
            .m_171514_(174, 100)
            .m_171481_(-9.0F, -17.0F, 16.0F, 2.0F, 13.0F, 13.0F)
            .m_171514_(166, 151)
            .m_171481_(-14.0F, -11.0F, -36.0F, 28.0F, 7.0F, 8.0F)
            .m_171514_(0, 216)
            .m_171481_(-12.0F, -8.0F, -38.0F, 24.0F, 4.0F, 2.0F)
            .m_171514_(284, 168)
            .m_171481_(-13.0F, -13.0F, -18.0F, 26.0F, 3.0F, 10.0F)
            .m_171514_(16, 183)
            .m_171481_(-13.0F, -12.0F, -28.0F, 26.0F, 2.0F, 10.0F)
            .m_171514_(284, 130)
            .m_171481_(11.0F, -15.0F, -29.0F, 5.0F, 4.0F, 13.0F)
            .m_171514_(320, 130)
            .m_171481_(-16.0F, -15.0F, -29.0F, 5.0F, 4.0F, 13.0F)
            .m_171514_(168, 183)
            .m_171481_(14.0F, -11.0F, -34.0F, 2.0F, 6.0F, 6.0F)
            .m_171514_(184, 183)
            .m_171481_(-16.0F, -11.0F, -34.0F, 2.0F, 6.0F, 6.0F)
            .m_171514_(146, 222)
            .m_171481_(-12.0F, -10.0F, -37.0F, 24.0F, 2.0F, 1.0F)
            .m_171514_(262, 216)
            .m_171481_(12.0F, -10.0F, -37.0F, 2.0F, 4.0F, 1.0F)
            .m_171514_(268, 216)
            .m_171481_(-14.0F, -10.0F, -37.0F, 2.0F, 4.0F, 1.0F)
            .m_171514_(120, 216)
            .m_171481_(-9.0F, -8.0F, -39.0F, 18.0F, 4.0F, 1.0F)
            .m_171514_(42, 222)
            .m_171481_(9.0F, -7.0F, -38.0F, 4.0F, 3.0F, 1.0F)
            .m_171514_(52, 222)
            .m_171481_(-13.0F, -7.0F, -38.0F, 4.0F, 3.0F, 1.0F)
            .m_171514_(300, 66)
            .m_171481_(14.0F, -15.0F, -11.0F, 2.0F, 9.0F, 21.0F)
            .m_171514_(0, 100)
            .m_171481_(-16.0F, -15.0F, -11.0F, 2.0F, 9.0F, 21.0F)
            .m_171514_(200, 183)
            .m_171481_(14.0F, -13.0F, -16.0F, 2.0F, 7.0F, 5.0F)
            .m_171514_(214, 183)
            .m_171481_(-16.0F, -13.0F, -16.0F, 2.0F, 7.0F, 5.0F)
            .m_171514_(356, 168)
            .m_171481_(14.0F, -13.0F, 10.0F, 2.0F, 7.0F, 6.0F)
            .m_171514_(0, 183)
            .m_171481_(-16.0F, -13.0F, 10.0F, 2.0F, 7.0F, 6.0F)
            .m_171514_(0, 130)
            .m_171481_(12.0F, -15.0F, -8.0F, 4.0F, 1.0F, 20.0F)
            .m_171514_(48, 130)
            .m_171481_(-16.0F, -15.0F, -8.0F, 4.0F, 1.0F, 20.0F)
            .m_171514_(286, 196)
            .m_171481_(16.0F, -13.0F, 10.0F, 1.0F, 5.0F, 5.0F)
            .m_171514_(298, 196)
            .m_171481_(-17.0F, -13.0F, 10.0F, 1.0F, 5.0F, 5.0F)
            .m_171514_(52, 216)
            .m_171481_(16.0F, -12.0F, -1.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(64, 216)
            .m_171481_(-17.0F, -12.0F, -1.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(334, 222)
            .m_171481_(16.0F, -16.0F, -5.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(342, 222)
            .m_171481_(-18.0F, -16.0F, -5.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(276, 207)
            .m_171481_(17.0F, -18.0F, -6.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(290, 207)
            .m_171481_(-20.0F, -18.0F, -6.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(264, 100)
            .m_171481_(-12.0F, -5.0F, -8.0F, 24.0F, 1.0F, 22.0F)
            .m_171514_(204, 66)
            .m_171481_(12.0F, -14.0F, -8.0F, 2.0F, 9.0F, 22.0F)
            .m_171514_(252, 66)
            .m_171481_(-14.0F, -14.0F, -8.0F, 2.0F, 9.0F, 22.0F)
            .m_171514_(228, 130)
            .m_171481_(-13.0F, -20.0F, 12.0F, 26.0F, 15.0F, 2.0F)
            .m_171514_(154, 207)
            .m_171481_(-12.0F, -11.0F, -8.0F, 24.0F, 4.0F, 4.0F)
            .m_171514_(0, 151)
            .m_171481_(-2.0F, -9.0F, -4.0F, 4.0F, 4.0F, 13.0F)
            .m_171514_(74, 207)
            .m_171481_(2.5F, -6.0F, 1.0F, 8.0F, 1.0F, 8.0F)
            .m_171514_(100, 196)
            .m_171481_(2.5F, -15.0F, 9.0F, 8.0F, 9.0F, 2.0F)
            .m_171514_(76, 216)
            .m_171481_(4.5F, -19.0F, 9.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(140, 196)
            .m_171481_(1.5F, -10.0F, 2.0F, 1.0F, 4.0F, 7.0F)
            .m_171514_(106, 207)
            .m_171481_(-10.5F, -6.0F, 1.0F, 8.0F, 1.0F, 8.0F)
            .m_171514_(120, 196)
            .m_171481_(-10.5F, -15.0F, 9.0F, 8.0F, 9.0F, 2.0F)
            .m_171514_(88, 216)
            .m_171481_(-8.5F, -19.0F, 9.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(156, 196)
            .m_171481_(-2.5F, -10.0F, 2.0F, 1.0F, 4.0F, 7.0F)
            .m_171514_(78, 222)
            .m_171481_(5.0F, -8.0F, -4.0F, 2.0F, 3.0F, 1.0F)
            .m_171514_(274, 216)
            .m_171481_(8.0F, -9.0F, -4.0F, 1.0F, 4.0F, 1.0F)
            .m_171514_(222, 216)
            .m_171481_(10.0F, -7.0F, -5.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(158, 216)
            .m_171481_(2.0F, -13.0F, -7.0F, 9.0F, 2.0F, 3.0F)
            .m_171514_(72, 196)
            .m_171481_(-2.0F, -10.0F, -1.0F, 4.0F, 1.0F, 10.0F)
            .m_171514_(206, 216)
            .m_171481_(-2.0F, -11.0F, 0.0F, 4.0F, 1.0F, 4.0F)
            .m_171514_(62, 222)
            .m_171481_(-1.0F, -13.0F, 1.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(350, 222)
            .m_171481_(-1.0F, -14.0F, 1.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(232, 216)
            .m_171481_(-2.0F, -11.0F, 5.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(84, 222)
            .m_171481_(10.0F, -14.0F, -2.0F, 1.0F, 3.0F, 1.0F)
            .m_171514_(88, 222)
            .m_171481_(2.0F, -14.0F, -2.0F, 1.0F, 3.0F, 1.0F)
            .m_171514_(132, 183)
            .m_171481_(10.5F, -10.0F, 1.0F, 1.0F, 4.0F, 8.0F)
            .m_171514_(310, 196)
            .m_171481_(10.5F, -14.0F, 7.0F, 1.0F, 6.0F, 4.0F)
            .m_171514_(270, 222)
            .m_171481_(2.5F, -7.0F, 0.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(0, 226)
            .m_171481_(1.5F, -8.0F, 5.0F, 1.0F, 2.0F, 1.0F)
            .m_171514_(150, 183)
            .m_171481_(-11.5F, -10.0F, 1.0F, 1.0F, 4.0F, 8.0F)
            .m_171514_(320, 196)
            .m_171481_(-11.5F, -14.0F, 7.0F, 1.0F, 6.0F, 4.0F)
            .m_171514_(288, 222)
            .m_171481_(-10.5F, -7.0F, 0.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(4, 226)
            .m_171481_(-2.5F, -8.0F, 5.0F, 1.0F, 2.0F, 1.0F)
            .m_171514_(88, 183)
            .m_171481_(11.0F, -11.0F, -3.0F, 1.0F, 2.0F, 10.0F)
            .m_171514_(110, 183)
            .m_171481_(-12.0F, -11.0F, -3.0F, 1.0F, 2.0F, 10.0F)
            .m_171514_(100, 216)
            .m_171481_(11.0F, -13.0F, -2.0F, 1.0F, 2.0F, 4.0F)
            .m_171514_(110, 216)
            .m_171481_(-12.0F, -13.0F, -2.0F, 1.0F, 2.0F, 4.0F)
            .m_171514_(138, 207)
            .m_171481_(7.0F, -21.0F, 11.0F, 2.0F, 7.0F, 2.0F)
            .m_171514_(146, 207)
            .m_171481_(-9.0F, -21.0F, 11.0F, 2.0F, 7.0F, 2.0F)
            .m_171514_(286, 216)
            .m_171481_(-9.0F, -21.0F, 11.0F, 18.0F, 2.0F, 2.0F)
            .m_171514_(366, 216)
            .m_171481_(-3.0F, -19.0F, 1.0F, 6.0F, 2.0F, 2.0F)
            .m_171514_(358, 222)
            .m_171481_(-1.0F, -21.0F, 2.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(252, 216)
            .m_171481_(5.5F, -10.0F, -6.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(364, 222)
            .m_171481_(1.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(370, 222)
            .m_171481_(-3.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(0, 196)
            .m_171481_(-13.0F, -22.0F, 2.0F, 26.0F, 1.0F, 10.0F)
            .m_171514_(210, 207)
            .m_171481_(-3.0F, -25.0F, 5.0F, 6.0F, 3.0F, 5.0F)
            .m_171514_(0, 222)
            .m_171481_(-3.0F, -25.0F, 4.0F, 6.0F, 3.0F, 1.0F)
            .m_171514_(232, 207)
            .m_171481_(12.0F, -21.0F, 10.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(240, 207)
            .m_171481_(-14.0F, -21.0F, 10.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(96, 130)
            .m_171481_(11.0F, -18.0F, 15.0F, 5.0F, 7.0F, 14.0F)
            .m_171514_(134, 130)
            .m_171481_(-16.0F, -18.0F, 15.0F, 5.0F, 7.0F, 14.0F)
            .m_171514_(248, 168)
            .m_171481_(14.0F, -14.0F, 29.0F, 2.0F, 8.0F, 7.0F)
            .m_171514_(266, 168)
            .m_171481_(-16.0F, -14.0F, 29.0F, 2.0F, 8.0F, 7.0F)
            .m_171514_(34, 151)
            .m_171481_(-14.0F, -14.0F, 28.0F, 28.0F, 8.0F, 8.0F)
            .m_171514_(92, 222)
            .m_171481_(-13.0F, -12.0F, 36.0F, 26.0F, 2.0F, 1.0F)
            .m_171514_(304, 207)
            .m_171481_(4.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(318, 207)
            .m_171481_(-7.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(332, 207)
            .m_171481_(8.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(346, 207)
            .m_171481_(-11.0F, -9.0F, 36.0F, 3.0F, 3.0F, 4.0F)
            .m_171514_(248, 207)
            .m_171481_(8.0F, -20.0F, 32.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(256, 207)
            .m_171481_(-10.0F, -20.0F, 32.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(240, 183)
            .m_171481_(-16.0F, -22.0F, 29.0F, 32.0F, 2.0F, 9.0F)
            .m_171514_(106, 151)
            .m_171481_(15.0F, -24.0F, 28.0F, 1.0F, 6.0F, 10.0F)
            .m_171514_(128, 151)
            .m_171481_(-16.0F, -24.0F, 28.0F, 1.0F, 6.0F, 10.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(12.5F, -5.5F, 22.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(284, 151).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(306, 151).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(328, 151).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(350, 151).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(13.0F, -5.5F, -22.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(88, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(108, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(128, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(148, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-12.5F, -5.5F, 22.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(0, 168).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(22, 168).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(44, 168).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(66, 168).m_171481_(-3.5F, -5.5F, -2.0F, 7.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-13.0F, -5.5F, -22.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(168, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(188, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(208, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(228, 168).m_171481_(-3.0F, -5.5F, -2.0F, 6.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_belt_l = p_body.m_171599_(
         "belt_l",
         CubeListBuilder.m_171558_().m_171514_(228, 183).m_171481_(-1.0F, 0.0F, -0.5F, 2.0F, 11.0F, 1.0F),
         PartPose.m_171423_(9.5F, -17.5F, 8.5F, 0.0F, 0.0F, 0.559F)
      );
      PartDefinition p_belt_r = p_body.m_171599_(
         "belt_r",
         CubeListBuilder.m_171558_().m_171514_(234, 183).m_171481_(-1.0F, 0.0F, -0.5F, 2.0F, 11.0F, 1.0F),
         PartPose.m_171423_(-9.5F, -17.5F, 8.5F, 0.0F, 0.0F, -0.559F)
      );
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(6.5F, -11.5F, -3.0F, -0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(306, 222)
            .m_171481_(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .m_171514_(322, 222)
            .m_171481_(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(264, 207)
            .m_171481_(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(270, 207)
            .m_171481_(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(242, 216)
            .m_171481_(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(104, 226)
            .m_171481_(-3.0F, -1.0F, -1.0F, 7.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.m_171599_(
         "ws_frame",
         CubeListBuilder.m_171558_()
            .m_171514_(150, 151)
            .m_171481_(11.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .m_171514_(158, 151)
            .m_171481_(-13.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F),
         PartPose.m_171423_(0.0F, -13.0F, -8.0F, -0.942F, 0.0F, 0.0F)
      );
      PartDefinition p_deck = p_body.m_171599_(
         "deck",
         CubeListBuilder.m_171558_()
            .m_171514_(46, 100)
            .m_171481_(-12.0F, -1.0F, 0.0F, 24.0F, 2.0F, 25.0F)
            .m_171514_(230, 196)
            .m_171481_(4.0F, -2.0F, 4.5F, 5.0F, 1.0F, 9.0F)
            .m_171514_(258, 196)
            .m_171481_(-9.0F, -2.0F, 4.5F, 5.0F, 1.0F, 9.0F),
         PartPose.m_171423_(0.0F, -20.0F, 12.0F, -0.262F, 0.0F, 0.0F)
      );
      PartDefinition p_siren_btn = p_body.m_171599_(
         "siren_btn", CubeListBuilder.m_171558_().m_171514_(376, 222).m_171481_(-6.0F, -10.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar = p_body.m_171599_(
         "bar",
         CubeListBuilder.m_171558_()
            .m_171514_(196, 222)
            .m_171481_(-9.0F, -23.0F, 2.0F, 18.0F, 1.0F, 2.0F)
            .m_171514_(70, 222)
            .m_171481_(-1.0F, -25.0F, 2.0F, 2.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_body.m_171599_(
         "bar_red", CubeListBuilder.m_171558_().m_171514_(326, 216).m_171481_(1.0F, -25.0F, 2.0F, 8.0F, 2.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_body.m_171599_(
         "bar_blue", CubeListBuilder.m_171558_().m_171514_(346, 216).m_171481_(-9.0F, -25.0F, 2.0F, 8.0F, 2.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_racing = p_body.m_171599_(
         "racing",
         CubeListBuilder.m_171558_()
            .m_171514_(14, 222)
            .m_171481_(13.0F, -6.0F, -38.0F, 4.0F, 1.0F, 3.0F)
            .m_171514_(28, 222)
            .m_171481_(-17.0F, -6.0F, -38.0F, 4.0F, 1.0F, 3.0F)
            .m_171514_(8, 226)
            .m_171481_(-13.0F, -15.0F, 37.0F, 26.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_cop = p_body.m_171599_(
         "cop",
         CubeListBuilder.m_171558_()
            .m_171514_(236, 222)
            .m_171481_(-8.0F, -6.0F, -40.0F, 16.0F, 2.0F, 1.0F)
            .m_171514_(278, 216)
            .m_171481_(7.0F, -8.0F, -39.0F, 1.0F, 4.0F, 1.0F)
            .m_171514_(282, 216)
            .m_171481_(-8.0F, -8.0F, -39.0F, 1.0F, 4.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_street = p_body.m_171599_(
         "street",
         CubeListBuilder.m_171558_()
            .m_171514_(68, 66)
            .m_171481_(14.0F, -4.0F, -16.0F, 2.0F, 1.0F, 32.0F)
            .m_171514_(136, 66)
            .m_171481_(-16.0F, -4.0F, -16.0F, 2.0F, 1.0F, 32.0F)
            .m_171514_(62, 226)
            .m_171481_(-10.0F, -3.0F, -39.0F, 20.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_taxi = p_body.m_171599_(
         "taxi", CubeListBuilder.m_171558_().m_171514_(182, 216).m_171481_(-5.0F, -25.0F, 2.0F, 10.0F, 3.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(172, 130)
            .m_171481_(13.0F, -21.0F, -3.0F, 1.0F, 6.0F, 13.0F)
            .m_171514_(200, 130)
            .m_171481_(-14.0F, -21.0F, -3.0F, 1.0F, 6.0F, 13.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_().m_171514_(238, 151).m_171481_(-11.0F, -14.0F, -0.5F, 22.0F, 14.0F, 1.0F),
         PartPose.m_171423_(0.0F, -13.0F, -8.0F, -0.942F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 384, 320);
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

   public void setSkin(int skin) {
      this.racing.f_104207_ = skin == 1;
      this.cop.f_104207_ = skin == 2;
      this.street.f_104207_ = skin == 3;
      this.taxi.f_104207_ = skin == 4;
      this.barsOn = skin == 2;
      this.bar.f_104207_ = this.barsOn;
      this.sirenBtn.f_104207_ = this.barsOn;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.f_104207_ = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.f_104207_ = this.barsOn && (phase == -2 || phase == 1);
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(SupercarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
