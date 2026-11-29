package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.MotorcycleEntity;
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

public class MotorcycleModel extends EntityModel<MotorcycleEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "motorcycle"), "main");
   private final ModelPart root;
   private final ModelPart frontWheel;
   private final ModelPart rearWheel;
   private final ModelPart steer;
   private final ModelPart kickstand;
   private final ModelPart police;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart deliveryBox;

   public MotorcycleModel(ModelPart root) {
      this.root = root;
      ModelPart bike = root.m_171324_("bike");
      this.rearWheel = bike.m_171324_("rear_wheel");
      this.steer = bike.m_171324_("steer");
      this.frontWheel = this.steer.m_171324_("fork").m_171324_("front_wheel");
      this.kickstand = bike.m_171324_("kickstand");
      this.police = bike.m_171324_("police");
      this.barRed = this.police.m_171324_("bar_red");
      this.barBlue = this.police.m_171324_("bar_blue");
      this.deliveryBox = bike.m_171324_("delivery_box");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition bike = root.m_171599_(
         "bike",
         CubeListBuilder.m_171558_()
            .m_171514_(218, 0)
            .m_171481_(-2.5F, -11.1F, -5.0F, 5.0F, 5.0F, 8.0F)
            .m_171514_(128, 27)
            .m_171481_(-2.0F, -13.0F, -4.9F, 4.0F, 2.0F, 5.0F)
            .m_171514_(102, 27)
            .m_171481_(2.5F, -10.6F, -2.5F, 1.0F, 4.0F, 4.0F)
            .m_171514_(234, 27)
            .m_171481_(-3.5F, -10.6F, -3.0F, 1.0F, 4.0F, 3.0F)
            .m_171514_(38, 35)
            .m_171481_(2.4F, -7.7F, 3.0F, 1.0F, 3.0F, 3.0F)
            .m_171514_(28, 35)
            .m_171481_(-2.0F, -10.7F, -6.9F, 4.0F, 5.0F, 1.0F)
            .m_171514_(64, 14)
            .m_171481_(-3.0F, -4.8F, -7.0F, 6.0F, 2.0F, 9.0F)
            .m_171514_(86, 35)
            .m_171481_(-2.0F, -5.6F, -10.3F, 4.0F, 2.0F, 3.0F)
            .m_171514_(30, 0)
            .m_171481_(3.1F, -10.9F, -10.0F, 1.0F, 5.0F, 9.0F)
            .m_171514_(178, 35)
            .m_171481_(3.7F, -12.9F, -13.0F, 3.0F, 1.0F, 3.0F)
            .m_171514_(202, 35)
            .m_171481_(6.4F, -12.9F, -13.0F, 1.0F, 1.0F, 3.0F)
            .m_171514_(50, 0)
            .m_171481_(-4.1F, -10.9F, -10.0F, 1.0F, 5.0F, 9.0F)
            .m_171514_(190, 35)
            .m_171481_(-6.7F, -12.9F, -13.0F, 3.0F, 1.0F, 3.0F)
            .m_171514_(210, 35)
            .m_171481_(-7.4F, -12.9F, -13.0F, 1.0F, 1.0F, 3.0F)
            .m_171514_(120, 42)
            .m_171481_(3.2F, -19.9F, -9.9F, 1.0F, 2.0F, 1.0F)
            .m_171514_(66, 42)
            .m_171481_(3.4F, -21.3F, -9.3F, 3.0F, 2.0F, 1.0F)
            .m_171514_(124, 42)
            .m_171481_(-4.2F, -19.9F, -9.9F, 1.0F, 2.0F, 1.0F)
            .m_171514_(74, 42)
            .m_171481_(-6.4F, -21.3F, -9.3F, 3.0F, 2.0F, 1.0F)
            .m_171514_(190, 0)
            .m_171481_(-2.5F, -16.5F, -7.1F, 5.0F, 4.0F, 9.0F)
            .m_171514_(30, 27)
            .m_171481_(-1.5F, -17.5F, -6.5F, 3.0F, 1.0F, 7.0F)
            .m_171514_(78, 27)
            .m_171481_(2.3F, -15.5F, -4.5F, 1.0F, 3.0F, 5.0F)
            .m_171514_(90, 27)
            .m_171481_(-3.3F, -15.5F, -4.5F, 1.0F, 3.0F, 5.0F)
            .m_171514_(124, 14)
            .m_171481_(-2.5F, -11.9F, -1.7F, 5.0F, 2.0F, 9.0F)
            .m_171514_(164, 27)
            .m_171481_(-1.5F, -12.1F, 8.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(234, 35)
            .m_171481_(-0.5F, -11.2F, 12.6F, 1.0F, 2.0F, 2.0F)
            .m_171514_(82, 42)
            .m_171481_(-1.5F, -10.4F, 14.3F, 3.0F, 2.0F, 1.0F)
            .m_171514_(50, 27)
            .m_171481_(3.1F, -7.0F, 4.5F, 1.0F, 2.0F, 6.0F)
            .m_171514_(46, 35)
            .m_171481_(3.1F, -6.9F, 0.3F, 1.0F, 3.0F, 3.0F)
            .m_171514_(158, 42)
            .m_171481_(2.7F, -4.9F, 1.3F, 3.0F, 1.0F, 1.0F)
            .m_171514_(64, 27)
            .m_171481_(-4.1F, -7.0F, 4.5F, 1.0F, 2.0F, 6.0F)
            .m_171514_(54, 35)
            .m_171481_(-4.1F, -6.9F, 0.3F, 1.0F, 3.0F, 3.0F)
            .m_171514_(166, 42)
            .m_171481_(-5.7F, -4.9F, 1.3F, 3.0F, 1.0F, 1.0F)
            .m_171514_(242, 27)
            .m_171481_(-1.0F, -10.5F, 5.0F, 2.0F, 5.0F, 2.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_shell = bike.m_171599_(
         "shell",
         CubeListBuilder.m_171558_()
            .m_171514_(94, 14)
            .m_171481_(-3.0F, -0.4F, -9.0F, 6.0F, 2.0F, 9.0F)
            .m_171514_(0, 14)
            .m_171481_(3.0F, 0.6F, -9.0F, 1.0F, 4.0F, 9.0F)
            .m_171514_(20, 14)
            .m_171481_(-4.0F, 0.6F, -9.0F, 1.0F, 4.0F, 9.0F)
            .m_171514_(18, 42)
            .m_171481_(-3.0F, 2.4F, -9.5F, 6.0F, 1.0F, 2.0F)
            .m_171514_(178, 14)
            .m_171481_(-3.0F, 4.1F, -9.0F, 6.0F, 1.0F, 9.0F)
            .m_171514_(98, 42)
            .m_171481_(0.6F, 1.4F, -9.8F, 2.0F, 2.0F, 1.0F)
            .m_171514_(104, 42)
            .m_171481_(-2.6F, 1.4F, -9.8F, 2.0F, 2.0F, 1.0F)
            .m_171514_(116, 42)
            .m_171481_(-0.5F, 1.4F, -9.9F, 1.0F, 2.0F, 1.0F)
            .m_171514_(208, 14)
            .m_171481_(-2.0F, 1.1F, -8.5F, 4.0F, 3.0F, 7.0F),
         PartPose.m_171423_(0.0F, -18.0F, -8.6F, 0.262F, 0.0F, 0.0F)
      );
      PartDefinition p_windscreen = bike.m_171599_(
         "windscreen",
         CubeListBuilder.m_171558_().m_171514_(16, 35).m_171481_(-2.5F, -4.9F, -0.5F, 5.0F, 5.0F, 1.0F),
         PartPose.m_171423_(0.0F, -18.4F, -9.8F, -0.593F, 0.0F, 0.0F)
      );
      PartDefinition p_tail = bike.m_171599_(
         "tail",
         CubeListBuilder.m_171558_()
            .m_171514_(152, 14)
            .m_171481_(-2.5F, -2.9F, -1.0F, 5.0F, 3.0F, 8.0F)
            .m_171514_(128, 42)
            .m_171481_(-2.0F, -2.1F, 7.0F, 4.0F, 1.0F, 1.0F)
            .m_171514_(146, 27)
            .m_171481_(-1.5F, -0.1F, -0.5F, 3.0F, 1.0F, 6.0F),
         PartPose.m_171423_(0.0F, -11.0F, 6.0F, 0.227F, 0.0F, 0.0F)
      );
      PartDefinition p_exhaust = bike.m_171599_(
         "exhaust",
         CubeListBuilder.m_171558_()
            .m_171514_(40, 14)
            .m_171481_(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 10.0F)
            .m_171514_(110, 42)
            .m_171481_(-1.0F, -1.2F, 9.8F, 2.0F, 2.0F, 1.0F)
            .m_171514_(134, 35)
            .m_171481_(-1.0F, 0.3F, -1.2F, 2.0F, 3.0F, 2.0F),
         PartPose.m_171423_(-3.8F, -6.4F, 1.0F, 0.175F, 0.0F, 0.0F)
      );
      PartDefinition p_kickstand = bike.m_171599_(
         "kickstand",
         CubeListBuilder.m_171558_()
            .m_171514_(62, 35)
            .m_171481_(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F)
            .m_171514_(90, 42)
            .m_171481_(-1.0F, 4.8F, -1.0F, 2.0F, 1.0F, 2.0F),
         PartPose.m_171423_(3.6F, -5.0F, 1.0F, 0.0F, 0.0F, -0.349F)
      );
      PartDefinition p_police = bike.m_171599_(
         "police",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 42)
            .m_171481_(-3.5F, -15.5F, 8.5F, 7.0F, 1.0F, 2.0F)
            .m_171514_(186, 42)
            .m_171481_(-0.5F, -18.5F, -1.0F, 1.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_police.m_171599_(
         "bar_red", CubeListBuilder.m_171558_().m_171514_(46, 42).m_171481_(-3.25F, -16.5F, 8.5F, 3.0F, 1.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_police.m_171599_(
         "bar_blue", CubeListBuilder.m_171558_().m_171514_(56, 42).m_171481_(0.25F, -16.5F, 8.5F, 3.0F, 1.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_delivery_box = bike.m_171599_(
         "delivery_box",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-4.0F, -21.5F, 8.5F, 8.0F, 7.0F, 7.0F)
            .m_171514_(0, 27)
            .m_171481_(-4.0F, -22.4F, 8.5F, 8.0F, 1.0F, 7.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel = bike.m_171599_(
         "rear_wheel",
         CubeListBuilder.m_171558_().m_171514_(148, 35).m_171481_(-3.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F),
         PartPose.m_171423_(0.0F, -5.5F, 10.0F, 0.4F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t0 = p_rear_wheel.m_171599_(
         "rear_wheel_t0", CubeListBuilder.m_171558_().m_171514_(70, 0).m_171481_(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t1 = p_rear_wheel.m_171599_(
         "rear_wheel_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 0).m_171481_(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t2 = p_rear_wheel.m_171599_(
         "rear_wheel_t2",
         CubeListBuilder.m_171558_().m_171514_(102, 0).m_171481_(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t3 = p_rear_wheel.m_171599_(
         "rear_wheel_t3",
         CubeListBuilder.m_171558_().m_171514_(118, 0).m_171481_(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_d0 = p_rear_wheel.m_171599_(
         "rear_wheel_d0", CubeListBuilder.m_171558_().m_171514_(210, 27).m_171481_(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_d1 = p_rear_wheel.m_171599_(
         "rear_wheel_d1",
         CubeListBuilder.m_171558_().m_171514_(222, 27).m_171481_(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_steer = bike.m_171599_(
         "steer",
         CubeListBuilder.m_171558_()
            .m_171514_(66, 35)
            .m_171481_(-3.5F, -0.6F, -1.7F, 7.0F, 2.0F, 3.0F)
            .m_171514_(100, 35)
            .m_171481_(-2.0F, -2.4F, -0.3F, 4.0F, 2.0F, 3.0F)
            .m_171514_(138, 42)
            .m_171481_(1.9F, 0.7F, -0.1F, 4.0F, 1.0F, 1.0F)
            .m_171514_(174, 42)
            .m_171481_(5.4F, 0.9F, 0.1F, 2.0F, 1.0F, 1.0F)
            .m_171514_(218, 35)
            .m_171481_(5.9F, 0.1F, -3.3F, 1.0F, 1.0F, 3.0F)
            .m_171514_(148, 42)
            .m_171481_(-5.9F, 0.7F, -0.1F, 4.0F, 1.0F, 1.0F)
            .m_171514_(180, 42)
            .m_171481_(-7.4F, 0.9F, 0.1F, 2.0F, 1.0F, 1.0F)
            .m_171514_(226, 35)
            .m_171481_(-6.9F, 0.1F, -3.3F, 1.0F, 1.0F, 3.0F)
            .m_171514_(190, 42)
            .m_171481_(2.5F, -0.3F, 0.4F, 1.0F, 1.0F, 1.0F)
            .m_171514_(194, 42)
            .m_171481_(-3.5F, -0.3F, 0.4F, 1.0F, 1.0F, 1.0F)
            .m_171514_(198, 42)
            .m_171481_(-0.5F, -3.1F, 0.7F, 1.0F, 1.0F, 1.0F),
         PartPose.m_171419_(0.0F, -16.5F, -7.0F)
      );
      PartDefinition p_fork = p_steer.m_171599_(
         "fork",
         CubeListBuilder.m_171558_()
            .m_171514_(112, 27)
            .m_171481_(2.3F, 1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(0, 35)
            .m_171481_(2.3F, 6.5F, -1.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(114, 35)
            .m_171481_(2.3F, 11.0F, -1.5F, 2.0F, 2.0F, 3.0F)
            .m_171514_(120, 27)
            .m_171481_(-4.3F, 1.0F, -1.0F, 2.0F, 6.0F, 2.0F)
            .m_171514_(8, 35)
            .m_171481_(-4.3F, 6.5F, -1.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(124, 35)
            .m_171481_(-4.3F, 11.0F, -1.5F, 2.0F, 2.0F, 3.0F)
            .m_171514_(142, 35)
            .m_171481_(2.5F, 8.9F, 1.0F, 1.0F, 3.0F, 2.0F)
            .m_171514_(230, 14)
            .m_171481_(-2.0F, 5.1F, -4.5F, 4.0F, 1.0F, 8.0F)
            .m_171514_(34, 42)
            .m_171481_(-2.0F, 5.7F, -6.0F, 4.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, -0.419F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel = p_fork.m_171599_(
         "front_wheel",
         CubeListBuilder.m_171558_().m_171514_(164, 35).m_171481_(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.m_171423_(0.0F, 12.0F, 0.0F, 0.4F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t0 = p_front_wheel.m_171599_(
         "front_wheel_t0",
         CubeListBuilder.m_171558_().m_171514_(134, 0).m_171481_(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t1 = p_front_wheel.m_171599_(
         "front_wheel_t1",
         CubeListBuilder.m_171558_().m_171514_(148, 0).m_171481_(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t2 = p_front_wheel.m_171599_(
         "front_wheel_t2",
         CubeListBuilder.m_171558_().m_171514_(162, 0).m_171481_(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t3 = p_front_wheel.m_171599_(
         "front_wheel_t3",
         CubeListBuilder.m_171558_().m_171514_(176, 0).m_171481_(-1.5F, -5.0F, -2.0F, 3.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_d0 = p_front_wheel.m_171599_(
         "front_wheel_d0",
         CubeListBuilder.m_171558_().m_171514_(182, 27).m_171481_(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_d1 = p_front_wheel.m_171599_(
         "front_wheel_d1",
         CubeListBuilder.m_171558_().m_171514_(196, 27).m_171481_(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 256, 256);
   }

   public void pose(float wheelRot, float steerRot, boolean parked) {
      this.frontWheel.f_104203_ = wheelRot;
      this.rearWheel.f_104203_ = wheelRot;
      this.steer.f_104204_ = steerRot;
      this.kickstand.f_104207_ = parked;
   }

   public void setSkin(int skin) {
      this.police.f_104207_ = skin == 1;
      this.deliveryBox.f_104207_ = skin == 2;
      this.barRed.f_104207_ = true;
      this.barBlue.f_104207_ = true;
   }

   public void setBarPhase(int phase) {
      this.barRed.f_104207_ = phase == 0;
      this.barBlue.f_104207_ = phase == 1;
   }

   public void setupAnim(MotorcycleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
