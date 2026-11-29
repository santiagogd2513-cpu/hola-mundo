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
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.steerL = this.body.m_171324_("steer_l");
      this.steerR = this.body.m_171324_("steer_r");
      this.wheels = new ModelPart[]{
         this.steerL.m_171324_("wheel_fl"),
         this.steerR.m_171324_("wheel_fr"),
         this.body.m_171324_("wheel_r0l"),
         this.body.m_171324_("wheel_r0r"),
         this.body.m_171324_("wheel_r1l"),
         this.body.m_171324_("wheel_r1r")
      };
      this.steeringWheel = this.body.m_171324_("steering_tilt").m_171324_("steering_wheel");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 59)
            .m_171481_(-10.0F, -13.0F, -54.0F, 20.0F, 4.0F, 46.0F)
            .m_171514_(0, 109)
            .m_171481_(-10.0F, -13.0F, -8.0F, 20.0F, 4.0F, 34.0F)
            .m_171514_(108, 109)
            .m_171481_(-10.0F, -13.0F, 26.0F, 20.0F, 4.0F, 32.0F)
            .m_171514_(148, 59)
            .m_171481_(-12.0F, -19.0F, -52.0F, 24.0F, 7.0F, 32.0F)
            .m_171514_(30, 213)
            .m_171481_(20.0F, -21.0F, 4.0F, 6.0F, 12.0F, 16.0F)
            .m_171514_(74, 213)
            .m_171481_(-26.0F, -21.0F, 4.0F, 6.0F, 12.0F, 16.0F)
            .m_171514_(88, 341)
            .m_171481_(14.0F, -9.0F, 61.0F, 8.0F, 6.0F, 1.0F)
            .m_171514_(106, 341)
            .m_171481_(-22.0F, -9.0F, 61.0F, 8.0F, 6.0F, 1.0F)
            .m_171514_(88, 242)
            .m_171481_(-14.0F, -15.0F, 26.0F, 28.0F, 2.0F, 20.0F)
            .m_171514_(222, 328)
            .m_171481_(-2.0F, -16.0F, 34.0F, 4.0F, 1.0F, 10.0F)
            .m_171514_(184, 242)
            .m_171481_(13.0F, -19.0F, -54.0F, 10.0F, 2.0F, 20.0F)
            .m_171514_(244, 242)
            .m_171481_(-23.0F, -19.0F, -54.0F, 10.0F, 2.0F, 20.0F)
            .m_171514_(0, 147)
            .m_171481_(13.0F, -19.0F, 22.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(84, 147)
            .m_171481_(-23.0F, -19.0F, 22.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(140, 181)
            .m_171481_(-19.0F, -15.0F, -18.0F, 38.0F, 2.0F, 28.0F)
            .m_171514_(120, 0)
            .m_171481_(18.0F, -46.0F, -16.0F, 2.0F, 31.0F, 24.0F)
            .m_171514_(172, 0)
            .m_171481_(-20.0F, -46.0F, -16.0F, 2.0F, 31.0F, 24.0F)
            .m_171514_(296, 287)
            .m_171481_(20.0F, -11.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .m_171514_(340, 287)
            .m_171481_(-24.0F, -11.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .m_171514_(0, 309)
            .m_171481_(20.0F, -13.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .m_171514_(44, 309)
            .m_171481_(-24.0F, -13.0F, -14.0F, 4.0F, 1.0F, 18.0F)
            .m_171514_(212, 341)
            .m_171481_(20.0F, -34.0F, -14.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(224, 341)
            .m_171481_(-21.0F, -34.0F, -14.0F, 1.0F, 1.0F, 5.0F)
            .m_171514_(168, 147)
            .m_171481_(-19.0F, -46.0F, 8.0F, 38.0F, 31.0F, 2.0F)
            .m_171514_(250, 309)
            .m_171481_(-14.0F, -32.0F, -20.0F, 28.0F, 10.0F, 5.0F)
            .m_171514_(118, 213)
            .m_171481_(-3.0F, -22.0F, -14.0F, 6.0F, 7.0F, 18.0F)
            .m_171514_(80, 341)
            .m_171481_(-1.0F, -28.0F, -10.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(166, 213)
            .m_171481_(-17.0F, -21.0F, 10.0F, 34.0F, 6.0F, 18.0F)
            .m_171514_(260, 59)
            .m_171481_(-19.0F, -52.0F, 28.0F, 38.0F, 37.0F, 2.0F)
            .m_171514_(130, 328)
            .m_171481_(3.0F, -17.0F, -9.0F, 10.0F, 2.0F, 10.0F)
            .m_171514_(112, 309)
            .m_171481_(3.0F, -31.0F, 1.0F, 10.0F, 14.0F, 2.0F)
            .m_171514_(124, 341)
            .m_171481_(5.0F, -36.0F, 1.0F, 6.0F, 5.0F, 2.0F)
            .m_171514_(170, 328)
            .m_171481_(-13.0F, -17.0F, -9.0F, 10.0F, 2.0F, 10.0F)
            .m_171514_(136, 309)
            .m_171481_(-13.0F, -31.0F, 1.0F, 10.0F, 14.0F, 2.0F)
            .m_171514_(140, 341)
            .m_171481_(-11.0F, -36.0F, 1.0F, 6.0F, 5.0F, 2.0F)
            .m_171514_(68, 341)
            .m_171481_(7.0F, -27.0F, -16.0F, 2.0F, 5.0F, 4.0F)
            .m_171514_(128, 351)
            .m_171481_(1.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(134, 351)
            .m_171481_(-3.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(140, 351)
            .m_171481_(-9.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(146, 351)
            .m_171481_(-6.0F, -30.0F, -15.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(224, 0)
            .m_171481_(-15.0F, -37.0F, -52.0F, 30.0F, 18.0F, 34.0F)
            .m_171514_(272, 181)
            .m_171481_(-6.0F, -39.0F, -50.0F, 12.0F, 2.0F, 28.0F)
            .m_171514_(0, 242)
            .m_171481_(-20.0F, -24.0F, -20.0F, 40.0F, 9.0F, 4.0F)
            .m_171514_(304, 242)
            .m_171481_(-12.0F, -37.0F, -54.0F, 24.0F, 20.0F, 2.0F)
            .m_171514_(236, 341)
            .m_171481_(-13.0F, -39.0F, -55.0F, 26.0F, 2.0F, 3.0F)
            .m_171514_(316, 309)
            .m_171481_(15.0F, -30.0F, -52.0F, 6.0F, 8.0F, 6.0F)
            .m_171514_(340, 309)
            .m_171481_(-21.0F, -30.0F, -52.0F, 6.0F, 8.0F, 6.0F)
            .m_171514_(0, 328)
            .m_171481_(-21.0F, -16.0F, -60.0F, 42.0F, 7.0F, 6.0F)
            .m_171514_(0, 341)
            .m_171481_(-14.0F, -9.0F, -56.0F, 28.0F, 4.0F, 6.0F)
            .m_171514_(330, 341)
            .m_171481_(8.0F, -13.0F, -61.0F, 4.0F, 3.0F, 1.0F)
            .m_171514_(340, 341)
            .m_171481_(-12.0F, -13.0F, -61.0F, 4.0F, 3.0F, 1.0F)
            .m_171514_(294, 341)
            .m_171481_(-5.0F, -14.0F, -61.0F, 10.0F, 4.0F, 1.0F)
            .m_171514_(0, 181)
            .m_171481_(-20.0F, -48.0F, -20.0F, 40.0F, 2.0F, 30.0F)
            .m_171514_(250, 328)
            .m_171481_(-20.0F, -46.0F, -26.0F, 40.0F, 2.0F, 8.0F)
            .m_171514_(0, 0)
            .m_171481_(-20.0F, -54.0F, 10.0F, 40.0F, 39.0F, 20.0F)
            .m_171514_(88, 309)
            .m_171481_(18.0F, -46.0F, -20.0F, 2.0F, 14.0F, 4.0F)
            .m_171514_(100, 309)
            .m_171481_(-20.0F, -46.0F, -20.0F, 2.0F, 14.0F, 4.0F)
            .m_171514_(304, 109)
            .m_171481_(18.0F, -46.0F, 6.0F, 2.0F, 31.0F, 4.0F)
            .m_171514_(316, 109)
            .m_171481_(-20.0F, -46.0F, 6.0F, 2.0F, 31.0F, 4.0F)
            .m_171514_(202, 351)
            .m_171481_(20.0F, -37.0F, -15.0F, 4.0F, 1.0F, 1.0F)
            .m_171514_(212, 351)
            .m_171481_(-24.0F, -37.0F, -15.0F, 4.0F, 1.0F, 1.0F)
            .m_171514_(264, 287)
            .m_171481_(24.0F, -40.0F, -17.0F, 2.0F, 14.0F, 6.0F)
            .m_171514_(280, 287)
            .m_171481_(-26.0F, -40.0F, -17.0F, 2.0F, 14.0F, 6.0F)
            .m_171514_(132, 59)
            .m_171481_(21.0F, -62.0F, 10.0F, 2.0F, 48.0F, 2.0F)
            .m_171514_(140, 59)
            .m_171481_(-23.0F, -62.0F, 10.0F, 2.0F, 48.0F, 2.0F)
            .m_171514_(180, 341)
            .m_171481_(21.0F, -64.0F, 9.0F, 4.0F, 2.0F, 4.0F)
            .m_171514_(196, 341)
            .m_171481_(-25.0F, -64.0F, 9.0F, 4.0F, 2.0F, 4.0F)
            .m_171514_(152, 351)
            .m_171481_(-13.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(158, 351)
            .m_171481_(-7.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(164, 351)
            .m_171481_(-1.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(170, 351)
            .m_171481_(5.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(176, 351)
            .m_171481_(11.0F, -50.0F, -17.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(156, 341)
            .m_171481_(12.0F, -18.0F, 61.0F, 5.0F, 6.0F, 1.0F)
            .m_171514_(168, 341)
            .m_171481_(-17.0F, -18.0F, 61.0F, 5.0F, 6.0F, 1.0F)
            .m_171514_(352, 181)
            .m_171481_(20.0F, -51.0F, 13.0F, 1.0F, 15.0F, 14.0F)
            .m_171514_(0, 213)
            .m_171481_(-21.0F, -51.0F, 13.0F, 1.0F, 15.0F, 14.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(18.0F, -8.0F, -44.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(56, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(82, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(108, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(134, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l = p_body.m_171599_("wheel_r0l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 30.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r0l_t0 = p_wheel_r0l.m_171599_(
         "wheel_r0l_t0",
         CubeListBuilder.m_171558_().m_171514_(356, 242).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t1 = p_wheel_r0l.m_171599_(
         "wheel_r0l_t1",
         CubeListBuilder.m_171558_().m_171514_(0, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t2 = p_wheel_r0l.m_171599_(
         "wheel_r0l_t2",
         CubeListBuilder.m_171558_().m_171514_(28, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0l_t3 = p_wheel_r0l.m_171599_(
         "wheel_r0l_t3",
         CubeListBuilder.m_171558_().m_171514_(56, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l = p_body.m_171599_("wheel_r1l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 46.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r1l_t0 = p_wheel_r1l.m_171599_(
         "wheel_r1l_t0", CubeListBuilder.m_171558_().m_171514_(84, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t1 = p_wheel_r1l.m_171599_(
         "wheel_r1l_t1",
         CubeListBuilder.m_171558_().m_171514_(112, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t2 = p_wheel_r1l.m_171599_(
         "wheel_r1l_t2",
         CubeListBuilder.m_171558_().m_171514_(140, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1l_t3 = p_wheel_r1l.m_171599_(
         "wheel_r1l_t3",
         CubeListBuilder.m_171558_().m_171514_(168, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-18.0F, -8.0F, -44.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(160, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(186, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(212, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(238, 287).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r = p_body.m_171599_("wheel_r0r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 30.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r0r_t0 = p_wheel_r0r.m_171599_(
         "wheel_r0r_t0",
         CubeListBuilder.m_171558_().m_171514_(196, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t1 = p_wheel_r0r.m_171599_(
         "wheel_r0r_t1",
         CubeListBuilder.m_171558_().m_171514_(224, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t2 = p_wheel_r0r.m_171599_(
         "wheel_r0r_t2",
         CubeListBuilder.m_171558_().m_171514_(252, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r0r_t3 = p_wheel_r0r.m_171599_(
         "wheel_r0r_t3",
         CubeListBuilder.m_171558_().m_171514_(280, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r = p_body.m_171599_("wheel_r1r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 46.0F, 0.5F, 0.0F, 0.0F));
      PartDefinition p_wheel_r1r_t0 = p_wheel_r1r.m_171599_(
         "wheel_r1r_t0",
         CubeListBuilder.m_171558_().m_171514_(308, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t1 = p_wheel_r1r.m_171599_(
         "wheel_r1r_t1",
         CubeListBuilder.m_171558_().m_171514_(336, 265).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t2 = p_wheel_r1r.m_171599_(
         "wheel_r1r_t2",
         CubeListBuilder.m_171558_().m_171514_(0, 287).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_r1r_t3 = p_wheel_r1r.m_171599_(
         "wheel_r1r_t3",
         CubeListBuilder.m_171558_().m_171514_(28, 287).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(8.0F, -28.0F, -12.0F, -0.628F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(76, 351)
            .m_171481_(-5.0F, -6.0F, -1.0F, 11.0F, 1.0F, 2.0F)
            .m_171514_(102, 351)
            .m_171481_(-5.0F, 5.0F, -1.0F, 11.0F, 1.0F, 2.0F)
            .m_171514_(210, 328)
            .m_171481_(5.0F, -5.0F, -1.0F, 1.0F, 10.0F, 2.0F)
            .m_171514_(216, 328)
            .m_171481_(-5.0F, -5.0F, -1.0F, 1.0F, 10.0F, 2.0F)
            .m_171514_(316, 341)
            .m_171481_(-2.0F, -2.0F, -1.0F, 5.0F, 3.0F, 2.0F)
            .m_171514_(182, 351)
            .m_171481_(-4.0F, -1.0F, -1.0F, 9.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.m_171599_(
         "ws_frame",
         CubeListBuilder.m_171558_()
            .m_171514_(160, 309)
            .m_171481_(18.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .m_171514_(168, 309)
            .m_171481_(-20.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .m_171514_(0, 351)
            .m_171481_(-18.0F, -15.0F, -1.0F, 36.0F, 1.0F, 2.0F)
            .m_171514_(160, 309)
            .m_171481_(18.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .m_171514_(168, 309)
            .m_171481_(-20.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F)
            .m_171514_(0, 351)
            .m_171481_(-18.0F, 8.0F, -1.0F, 36.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, -32.0F, -20.0F, -0.14F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(212, 109)
            .m_171481_(19.0F, -46.0F, -16.0F, 1.0F, 13.0F, 22.0F)
            .m_171514_(258, 109)
            .m_171481_(-20.0F, -46.0F, -16.0F, 1.0F, 13.0F, 22.0F)
            .m_171514_(270, 213)
            .m_171481_(20.0F, -50.0F, 14.0F, 1.0F, 12.0F, 12.0F)
            .m_171514_(296, 213)
            .m_171481_(-21.0F, -50.0F, 14.0F, 1.0F, 12.0F, 12.0F)
            .m_171514_(96, 328)
            .m_171481_(-8.0F, -40.0F, 9.0F, 16.0F, 12.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_()
            .m_171514_(176, 309)
            .m_171481_(-18.0F, -14.0F, -0.5F, 36.0F, 14.0F, 1.0F)
            .m_171514_(176, 309)
            .m_171481_(-18.0F, 0.0F, -0.5F, 36.0F, 8.0F, 1.0F),
         PartPose.m_171423_(0.0F, -32.0F, -20.0F, -0.14F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 384, 384);
   }

   public void pose(float wheelRot, float steerRot) {
      for (ModelPart wheel : this.wheels) {
         wheel.f_104203_ = wheelRot;
      }

      this.steerL.f_104204_ = steerRot;
      this.steerR.f_104204_ = steerRot;
      this.steeringWheel.f_104205_ = -steerRot * 2.5F;
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(SemiTruckEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
