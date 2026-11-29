package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.BicycleEntity;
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

public class BicycleModel extends EntityModel<BicycleEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "bicycle"), "main");
   private final ModelPart root;
   private final ModelPart rearWheel;
   private final ModelPart frontWheel;
   private final ModelPart crank;
   private final ModelPart steer;
   private final ModelPart kickstand;
   private final ModelPart mtbFork;
   private final ModelPart mtbFrame;
   private final ModelPart raceBars;
   private final ModelPart raceDisc;
   private final ModelPart delFront;
   private final ModelPart delRear;
   private final ModelPart copRear;

   public BicycleModel(ModelPart root) {
      this.root = root;
      ModelPart bike = root.m_171324_("bike");
      this.rearWheel = bike.m_171324_("rear_wheel");
      this.crank = bike.m_171324_("crank");
      this.steer = bike.m_171324_("steer");
      this.frontWheel = this.steer.m_171324_("fork").m_171324_("front_wheel");
      this.kickstand = bike.m_171324_("kickstand");
      this.mtbFork = this.steer.m_171324_("fork").m_171324_("mtb_fork");
      this.mtbFrame = bike.m_171324_("mtb_frame");
      this.raceBars = this.steer.m_171324_("race_bars");
      this.raceDisc = this.rearWheel.m_171324_("race_disc");
      this.delFront = this.steer.m_171324_("del_front");
      this.delRear = bike.m_171324_("del_rear");
      this.copRear = bike.m_171324_("cop_rear");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_bike = root.m_171599_(
         "bike",
         CubeListBuilder.m_171558_()
            .m_171514_(40, 47)
            .m_171481_(-1.5F, -7.8F, -0.5F, 3.0F, 2.0F, 2.0F)
            .m_171514_(110, 47)
            .m_171481_(-0.5F, -15.6F, 2.3F, 1.0F, 3.0F, 1.0F)
            .m_171514_(40, 39)
            .m_171481_(-1.5F, -15.7F, -2.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(50, 47)
            .m_171481_(-1.0F, -15.7F, -4.5F, 2.0F, 1.0F, 3.0F)
            .m_171514_(60, 47)
            .m_171481_(-1.0F, -15.0F, 0.3F, 2.0F, 1.0F, 3.0F)
            .m_171514_(44, 18)
            .m_171481_(-1.0F, -12.1F, 4.0F, 2.0F, 1.0F, 9.0F)
            .m_171514_(34, 53)
            .m_171481_(-1.0F, -11.1F, 12.7F, 2.0F, 1.0F, 2.0F)
            .m_171514_(20, 39)
            .m_171481_(-2.0F, -13.4F, 6.7F, 4.0F, 1.0F, 6.0F)
            .m_171514_(118, 39)
            .m_171481_(0.9F, -11.7F, 8.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(122, 39)
            .m_171481_(-1.9F, -11.7F, 8.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(66, 53)
            .m_171481_(-1.0F, -12.0F, 13.6F, 2.0F, 2.0F, 1.0F)
            .m_171514_(0, 29)
            .m_171481_(-2.7F, -8.55F, 0.0F, 1.0F, 1.0F, 9.0F)
            .m_171514_(20, 29)
            .m_171481_(-2.7F, -4.75F, 0.0F, 1.0F, 1.0F, 9.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_seat_tube = p_bike.m_171599_(
         "seat_tube",
         CubeListBuilder.m_171558_().m_171514_(74, 29).m_171481_(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F),
         PartPose.m_171423_(0.0F, -6.8F, 0.5F, -1.902F, 0.0F, 0.0F)
      );
      PartDefinition p_top_tube = p_bike.m_171599_(
         "top_tube",
         CubeListBuilder.m_171558_().m_171514_(0, 18).m_171481_(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 9.0F),
         PartPose.m_171423_(0.0F, -13.5F, 2.7F, -0.051F, 0.0F, 0.0F)
      );
      PartDefinition p_down_tube = p_bike.m_171599_(
         "down_tube",
         CubeListBuilder.m_171558_().m_171514_(22, 18).m_171481_(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 9.0F),
         PartPose.m_171423_(0.0F, -6.8F, 0.5F, -0.583F, 0.0F, 0.0F)
      );
      PartDefinition p_chain_stay_l = p_bike.m_171599_(
         "chain_stay_l",
         CubeListBuilder.m_171558_().m_171514_(92, 29).m_171481_(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F),
         PartPose.m_171423_(1.5F, -6.8F, 0.5F, 2.981F, 0.0F, 0.0F)
      );
      PartDefinition p_seat_stay_l = p_bike.m_171599_(
         "seat_stay_l",
         CubeListBuilder.m_171558_().m_171514_(88, 18).m_171481_(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F),
         PartPose.m_171423_(1.5F, -12.8F, 3.0F, 2.216F, 0.0F, 0.0F)
      );
      PartDefinition p_chain_stay_r = p_bike.m_171599_(
         "chain_stay_r",
         CubeListBuilder.m_171558_().m_171514_(110, 29).m_171481_(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F),
         PartPose.m_171423_(-1.5F, -6.8F, 0.5F, 2.981F, 0.0F, 0.0F)
      );
      PartDefinition p_seat_stay_r = p_bike.m_171599_(
         "seat_stay_r",
         CubeListBuilder.m_171558_().m_171514_(108, 18).m_171481_(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F),
         PartPose.m_171423_(-1.5F, -12.8F, 3.0F, 2.216F, 0.0F, 0.0F)
      );
      PartDefinition p_head_tube = p_bike.m_171599_(
         "head_tube",
         CubeListBuilder.m_171558_().m_171514_(58, 39).m_171481_(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F),
         PartPose.m_171423_(0.0F, -14.728F, -6.009F, 1.307F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel = p_bike.m_171599_(
         "rear_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(12, 47)
            .m_171481_(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F)
            .m_171514_(70, 39)
            .m_171481_(-2.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F),
         PartPose.m_171423_(0.0F, -5.5F, 8.5F, 0.5F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t0 = p_rear_wheel.m_171599_(
         "rear_wheel_t0", CubeListBuilder.m_171558_().m_171514_(20, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t1 = p_rear_wheel.m_171599_(
         "rear_wheel_t1",
         CubeListBuilder.m_171558_().m_171514_(30, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t2 = p_rear_wheel.m_171599_(
         "rear_wheel_t2",
         CubeListBuilder.m_171558_().m_171514_(40, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t3 = p_rear_wheel.m_171599_(
         "rear_wheel_t3",
         CubeListBuilder.m_171558_().m_171514_(50, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_race_disc = p_rear_wheel.m_171599_(
         "race_disc", CubeListBuilder.m_171558_().m_171514_(0, 0).m_171481_(-0.5F, -4.5F, -4.5F, 1.0F, 9.0F, 9.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_crank = p_bike.m_171599_(
         "crank",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 39)
            .m_171481_(-2.7F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F)
            .m_171514_(0, 56)
            .m_171481_(-3.5F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F)
            .m_171514_(4, 47)
            .m_171481_(2.2F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F)
            .m_171514_(8, 47)
            .m_171481_(-3.7F, -3.6F, -0.5F, 1.0F, 4.0F, 1.0F)
            .m_171514_(14, 53)
            .m_171481_(2.2F, 2.8F, -1.0F, 3.0F, 1.0F, 2.0F)
            .m_171514_(24, 53)
            .m_171481_(-5.7F, -3.8F, -1.0F, 3.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, -6.8F, 0.5F, 0.225F, 0.0F, 0.0F)
      );
      PartDefinition p_crank_45 = p_crank.m_171599_(
         "crank_45",
         CubeListBuilder.m_171558_().m_171514_(10, 39).m_171481_(-2.7F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_kickstand = p_bike.m_171599_(
         "kickstand",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 47)
            .m_171481_(-0.5F, -0.1F, -0.5F, 1.0F, 5.0F, 1.0F)
            .m_171514_(72, 53)
            .m_171481_(-0.5F, 4.7F, -1.4F, 1.0F, 1.0F, 2.0F),
         PartPose.m_171423_(1.7F, -5.4F, 3.6F, 0.0F, 0.0F, -0.244F)
      );
      PartDefinition p_steer = p_bike.m_171599_(
         "steer",
         CubeListBuilder.m_171558_()
            .m_171514_(114, 47)
            .m_171481_(-0.5F, -2.9F, -0.2F, 1.0F, 3.0F, 1.0F)
            .m_171514_(92, 53)
            .m_171481_(-5.0F, -3.3F, 0.5F, 10.0F, 1.0F, 1.0F)
            .m_171514_(84, 53)
            .m_171481_(2.9F, -3.1F, 0.5F, 1.0F, 2.0F, 1.0F)
            .m_171514_(88, 53)
            .m_171481_(-3.9F, -3.1F, 0.5F, 1.0F, 2.0F, 1.0F)
            .m_171514_(16, 56)
            .m_171481_(4.6F, -3.3F, 0.5F, 2.0F, 1.0F, 1.0F)
            .m_171514_(70, 47)
            .m_171481_(3.7F, -2.6F, -2.2F, 1.0F, 1.0F, 3.0F)
            .m_171514_(22, 56)
            .m_171481_(-6.6F, -3.3F, 0.5F, 2.0F, 1.0F, 1.0F)
            .m_171514_(78, 47)
            .m_171481_(-4.7F, -2.6F, -2.2F, 1.0F, 1.0F, 3.0F)
            .m_171514_(42, 53)
            .m_171481_(0.6F, -4.0F, 0.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(50, 53)
            .m_171481_(0.6F, -4.9F, 0.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(78, 53)
            .m_171481_(-0.5F, -1.5F, -2.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(86, 47)
            .m_171481_(-1.0F, -2.2F, -3.6F, 2.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, -15.5F, -5.8F)
      );
      PartDefinition p_fork = p_steer.m_171599_(
         "fork",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 53)
            .m_171481_(-2.5F, 0.3F, -1.0F, 5.0F, 1.0F, 2.0F)
            .m_171514_(40, 29)
            .m_171481_(1.4F, 1.079F, -0.5F, 1.0F, 9.0F, 1.0F)
            .m_171514_(44, 29)
            .m_171481_(-2.4F, 1.079F, -0.5F, 1.0F, 9.0F, 1.0F)
            .m_171514_(66, 18)
            .m_171481_(-1.0F, 3.358F, -4.8F, 2.0F, 1.0F, 9.0F)
            .m_171514_(58, 53)
            .m_171481_(-1.0F, 4.458F, -5.8F, 2.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, -0.264F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel = p_fork.m_171599_(
         "front_wheel",
         CubeListBuilder.m_171558_().m_171514_(26, 47).m_171481_(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.m_171423_(0.0F, 10.358F, 0.0F, 0.5F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t0 = p_front_wheel.m_171599_(
         "front_wheel_t0", CubeListBuilder.m_171558_().m_171514_(60, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t1 = p_front_wheel.m_171599_(
         "front_wheel_t1",
         CubeListBuilder.m_171558_().m_171514_(70, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t2 = p_front_wheel.m_171599_(
         "front_wheel_t2",
         CubeListBuilder.m_171558_().m_171514_(80, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t3 = p_front_wheel.m_171599_(
         "front_wheel_t3",
         CubeListBuilder.m_171558_().m_171514_(90, 0).m_171481_(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_mtb_fork = p_fork.m_171599_(
         "mtb_fork",
         CubeListBuilder.m_171558_()
            .m_171514_(78, 39)
            .m_171481_(0.9F, 2.179F, -1.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(86, 39)
            .m_171481_(-2.9F, 2.179F, -1.0F, 2.0F, 4.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_race_bars = p_steer.m_171599_(
         "race_bars",
         CubeListBuilder.m_171558_()
            .m_171514_(102, 39)
            .m_171481_(4.1F, -3.1F, -1.9F, 1.0F, 3.0F, 3.0F)
            .m_171514_(110, 39)
            .m_171481_(-5.1F, -3.1F, -1.9F, 1.0F, 3.0F, 3.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_del_front = p_steer.m_171599_(
         "del_front", CubeListBuilder.m_171558_().m_171514_(48, 29).m_171481_(-4.0F, -0.8F, -7.5F, 8.0F, 4.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_mtb_frame = p_bike.m_171599_(
         "mtb_frame", CubeListBuilder.m_171558_().m_171514_(94, 39).m_171481_(0.8F, -12.0F, -2.6F, 2.0F, 4.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_del_rear = p_bike.m_171599_(
         "del_rear", CubeListBuilder.m_171558_().m_171514_(100, 0).m_171481_(-3.0F, -19.4F, 6.2F, 6.0F, 6.0F, 7.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_cop_rear = p_bike.m_171599_(
         "cop_rear",
         CubeListBuilder.m_171558_()
            .m_171514_(94, 47)
            .m_171481_(0.2F, -14.8F, 8.7F, 2.0F, 2.0F, 2.0F)
            .m_171514_(102, 47)
            .m_171481_(-2.2F, -14.8F, 8.7F, 2.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 128, 128);
   }

   public void pose(float wheelRot, float steerRot, boolean parked) {
      this.frontWheel.f_104203_ = wheelRot;
      this.rearWheel.f_104203_ = wheelRot;
      this.crank.f_104203_ = wheelRot * 0.45F;
      this.steer.f_104204_ = steerRot;
      this.kickstand.f_104207_ = parked;
   }

   public void setSkin(int skin) {
      this.mtbFork.f_104207_ = skin == 1;
      this.mtbFrame.f_104207_ = skin == 1;
      this.raceBars.f_104207_ = skin == 2;
      this.raceDisc.f_104207_ = skin == 2;
      this.delFront.f_104207_ = skin == 3;
      this.delRear.f_104207_ = skin == 3;
      this.copRear.f_104207_ = skin == 4;
   }

   public void setupAnim(BicycleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
