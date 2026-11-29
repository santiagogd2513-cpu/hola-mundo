package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.BulldozerEntity;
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

public class BulldozerModel extends EntityModel<BulldozerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "bulldozer"), "main");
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
   private final ModelPart blade;

   public BulldozerModel(ModelPart root) {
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
      this.police = this.body.m_171324_("police");
      this.delivery = this.body.m_171324_("delivery");
      this.construction = this.body.m_171324_("construction");
      this.fire = this.body.m_171324_("fire");
      this.bar = this.body.m_171324_("bar");
      this.barRed = this.body.m_171324_("bar_red");
      this.barBlue = this.body.m_171324_("bar_blue");
      this.sirenBtn = this.body.m_171324_("siren_btn");
      this.blade = this.body.m_171324_("blade");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 53)
            .m_171481_(9.0F, -2.0F, -24.0F, 8.0F, 2.0F, 46.0F)
            .m_171514_(108, 53)
            .m_171481_(-17.0F, -2.0F, -24.0F, 8.0F, 2.0F, 46.0F)
            .m_171514_(216, 53)
            .m_171481_(9.0F, -14.0F, -22.0F, 8.0F, 2.0F, 42.0F)
            .m_171514_(0, 101)
            .m_171481_(-17.0F, -14.0F, -22.0F, 8.0F, 2.0F, 42.0F)
            .m_171514_(32, 211)
            .m_171481_(10.0F, -6.0F, 8.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(52, 211)
            .m_171481_(-16.0F, -6.0F, 8.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(72, 211)
            .m_171481_(10.0F, -6.0F, -2.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(92, 211)
            .m_171481_(-16.0F, -6.0F, -2.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(112, 211)
            .m_171481_(10.0F, -6.0F, -12.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(132, 211)
            .m_171481_(-16.0F, -6.0F, -12.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(120, 0)
            .m_171481_(9.0F, -16.0F, -26.0F, 8.0F, 2.0F, 50.0F)
            .m_171514_(236, 0)
            .m_171481_(-17.0F, -16.0F, -26.0F, 8.0F, 2.0F, 50.0F)
            .m_171514_(0, 0)
            .m_171481_(-9.0F, -16.0F, -20.0F, 18.0F, 11.0F, 42.0F)
            .m_171514_(56, 145)
            .m_171481_(-8.0F, -26.0F, -24.0F, 16.0F, 10.0F, 18.0F)
            .m_171514_(328, 194)
            .m_171481_(-8.0F, -24.0F, -26.0F, 16.0F, 8.0F, 2.0F)
            .m_171514_(234, 211)
            .m_171481_(-7.0F, -23.0F, -27.0F, 14.0F, 6.0F, 1.0F)
            .m_171514_(72, 221)
            .m_171481_(5.0F, -25.0F, -27.0F, 3.0F, 3.0F, 1.0F)
            .m_171514_(80, 221)
            .m_171481_(-8.0F, -25.0F, -27.0F, 3.0F, 3.0F, 1.0F)
            .m_171514_(142, 194)
            .m_171481_(-9.0F, -26.0F, 16.0F, 18.0F, 10.0F, 6.0F)
            .m_171514_(348, 211)
            .m_171481_(5.0F, -24.0F, 22.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(356, 211)
            .m_171481_(-8.0F, -24.0F, 22.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(104, 221)
            .m_171481_(-3.0F, -10.0F, 22.0F, 6.0F, 2.0F, 1.0F)
            .m_171514_(234, 194)
            .m_171481_(-6.0F, -14.0F, 26.0F, 12.0F, 8.0F, 4.0F)
            .m_171514_(268, 211)
            .m_171481_(-8.0F, -16.0F, 22.0F, 16.0F, 2.0F, 4.0F)
            .m_171514_(226, 194)
            .m_171481_(5.0F, -38.0F, -18.0F, 2.0F, 12.0F, 2.0F)
            .m_171514_(308, 211)
            .m_171481_(4.0F, -40.0F, -19.0F, 4.0F, 2.0F, 4.0F)
            .m_171514_(124, 145)
            .m_171481_(-9.0F, -18.0F, -6.0F, 18.0F, 2.0F, 24.0F)
            .m_171514_(0, 211)
            .m_171481_(-4.0F, -20.0F, 2.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(206, 194)
            .m_171481_(-4.0F, -32.0F, 10.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(324, 211)
            .m_171481_(-2.0F, -36.0F, 10.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(288, 194)
            .m_171481_(-8.0F, -24.0F, -6.0F, 16.0F, 6.0F, 4.0F)
            .m_171514_(266, 194)
            .m_171481_(-9.0F, -22.0F, 0.0F, 3.0F, 4.0F, 8.0F)
            .m_171514_(88, 221)
            .m_171481_(-8.0F, -24.0F, 2.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(152, 211)
            .m_171481_(5.0F, -28.0F, 5.0F, 1.0F, 8.0F, 1.0F)
            .m_171514_(264, 211)
            .m_171481_(3.0F, -26.0F, 5.0F, 1.0F, 6.0F, 1.0F)
            .m_171514_(208, 145)
            .m_171481_(7.0F, -40.0F, -6.0F, 2.0F, 22.0F, 2.0F)
            .m_171514_(216, 145)
            .m_171481_(7.0F, -40.0F, 18.0F, 2.0F, 22.0F, 2.0F)
            .m_171514_(224, 145)
            .m_171481_(-9.0F, -40.0F, -6.0F, 2.0F, 22.0F, 2.0F)
            .m_171514_(232, 145)
            .m_171481_(-9.0F, -40.0F, 18.0F, 2.0F, 22.0F, 2.0F)
            .m_171514_(192, 101)
            .m_171481_(-10.0F, -42.0F, -8.0F, 20.0F, 2.0F, 28.0F)
            .m_171514_(142, 221)
            .m_171481_(6.0F, -42.0F, -9.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(150, 221)
            .m_171481_(-9.0F, -42.0F, -9.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(158, 221)
            .m_171481_(1.0F, -26.0F, -3.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(164, 221)
            .m_171481_(-3.0F, -26.0F, -3.0F, 2.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(13.0F, -7.0F, 20.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(280, 145).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(306, 145).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(332, 145).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(358, 145).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(13.0F, -7.0F, -22.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(0, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(26, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(52, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(78, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-13.0F, -7.0F, 20.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(104, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(130, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(156, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(182, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-13.0F, -7.0F, -22.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(208, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(234, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(260, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(286, 175).m_171481_(-4.0F, -7.0F, -2.5F, 8.0F, 14.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.m_171599_("police", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_delivery = p_body.m_171599_("delivery", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_construction = p_body.m_171599_("construction", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_fire = p_body.m_171599_("fire", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar = p_body.m_171599_("bar", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_red = p_body.m_171599_("bar_red", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_blue = p_body.m_171599_("bar_blue", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_siren_btn = p_body.m_171599_("siren_btn", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(0.0F, -24.0F, 0.0F, -0.698F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(118, 221)
            .m_171481_(-2.0F, -3.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(130, 221)
            .m_171481_(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(336, 211)
            .m_171481_(2.0F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F)
            .m_171514_(342, 211)
            .m_171481_(-3.0F, -2.0F, -1.0F, 1.0F, 4.0F, 2.0F)
            .m_171514_(96, 221)
            .m_171481_(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_blade = p_body.m_171599_(
         "blade",
         CubeListBuilder.m_171558_()
            .m_171514_(288, 101)
            .m_171481_(10.0F, -1.0F, -26.0F, 2.0F, 4.0F, 26.0F)
            .m_171514_(0, 145)
            .m_171481_(-12.0F, -1.0F, -26.0F, 2.0F, 4.0F, 26.0F)
            .m_171514_(0, 194)
            .m_171481_(-17.0F, -4.0F, -29.0F, 34.0F, 14.0F, 3.0F)
            .m_171514_(0, 221)
            .m_171481_(-17.0F, 8.0F, -31.0F, 34.0F, 2.0F, 2.0F)
            .m_171514_(156, 211)
            .m_171481_(-17.0F, -6.0F, -30.0F, 34.0F, 2.0F, 5.0F)
            .m_171514_(240, 145)
            .m_171481_(15.0F, -4.0F, -26.0F, 2.0F, 14.0F, 8.0F)
            .m_171514_(260, 145)
            .m_171481_(-17.0F, -4.0F, -26.0F, 2.0F, 14.0F, 8.0F)
            .m_171514_(190, 194)
            .m_171481_(8.0F, -14.0F, -12.0F, 2.0F, 13.0F, 2.0F)
            .m_171514_(198, 194)
            .m_171481_(-10.0F, -14.0F, -12.0F, 2.0F, 13.0F, 2.0F),
         PartPose.m_171423_(0.0F, -10.0F, -12.0F, -0.314F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(74, 194)
            .m_171481_(-8.0F, -38.0F, -6.0F, 16.0F, 16.0F, 1.0F)
            .m_171514_(100, 101)
            .m_171481_(8.0F, -38.0F, -4.0F, 1.0F, 16.0F, 22.0F)
            .m_171514_(146, 101)
            .m_171481_(-9.0F, -38.0F, -4.0F, 1.0F, 16.0F, 22.0F)
            .m_171514_(108, 194)
            .m_171481_(-8.0F, -38.0F, 18.0F, 16.0F, 16.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 384, 384);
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
      this.police.f_104207_ = skin == 1;
      this.delivery.f_104207_ = skin == 2;
      this.construction.f_104207_ = skin == 3;
      this.fire.f_104207_ = skin == 4;
      this.barsOn = skin == 1 || skin == 4;
      this.bar.f_104207_ = this.barsOn;
      this.sirenBtn.f_104207_ = this.barsOn || skin == 5;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.f_104207_ = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.f_104207_ = this.barsOn && (phase == -2 || phase == 1);
   }

   public void setBlade(float down) {
      this.blade.f_104203_ = -(1.0F - down) * 0.3142F;
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(BulldozerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
