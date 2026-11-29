package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DroneEntity;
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

public class DroneModel extends EntityModel<DroneEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "drone"), "main");
   private static final float QUARTER_PI = 0.7853982F;
   private static final float HALF_PI = 1.5707964F;
   private final ModelPart frame;
   private final ModelPart frontLeftRotor;
   private final ModelPart frontRightRotor;
   private final ModelPart rearLeftRotor;
   private final ModelPart rearRightRotor;

   public DroneModel(ModelPart root) {
      this.frame = root.m_171324_("frame");
      this.frontLeftRotor = this.frame.m_171324_("front_left_rotor");
      this.frontRightRotor = this.frame.m_171324_("front_right_rotor");
      this.rearLeftRotor = this.frame.m_171324_("rear_left_rotor");
      this.rearRightRotor = this.frame.m_171324_("rear_right_rotor");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition frame = root.m_171599_("frame", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 20.0F, 0.0F));
      frame.m_171599_("body", CubeListBuilder.m_171558_().m_171514_(0, 0).m_171481_(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F), PartPose.f_171404_);
      frame.m_171599_("top_shell", CubeListBuilder.m_171558_().m_171514_(24, 0).m_171481_(-2.0F, -2.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.f_171404_);
      frame.m_171599_("battery", CubeListBuilder.m_171558_().m_171514_(40, 0).m_171481_(-2.0F, 1.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.f_171404_);
      frame.m_171599_("antenna", CubeListBuilder.m_171558_().m_171514_(48, 13).m_171481_(1.0F, -5.0F, 1.0F, 1.0F, 3.0F, 1.0F), PartPose.f_171404_);
      frame.m_171599_(
         "arm_a",
         CubeListBuilder.m_171558_().m_171514_(0, 8).m_171481_(-10.0F, -0.5F, -1.0F, 20.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.0F, 0.7853982F, 0.0F)
      );
      frame.m_171599_(
         "arm_b",
         CubeListBuilder.m_171558_().m_171514_(0, 8).m_171481_(-10.0F, -0.5F, -1.0F, 20.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.0F, -0.7853982F, 0.0F)
      );
      frame.m_171599_("front_left_motor", motorBuilder(44, 8), PartPose.m_171419_(-7.0F, -1.0F, -7.0F));
      frame.m_171599_("front_right_motor", motorBuilder(44, 8), PartPose.m_171419_(7.0F, -1.0F, -7.0F));
      frame.m_171599_("rear_left_motor", motorBuilder(0, 13), PartPose.m_171419_(-7.0F, -1.0F, 7.0F));
      frame.m_171599_("rear_right_motor", motorBuilder(0, 13), PartPose.m_171419_(7.0F, -1.0F, 7.0F));
      addRotor(frame, "front_left_rotor", -7.0F, -7.0F);
      addRotor(frame, "front_right_rotor", 7.0F, -7.0F);
      addRotor(frame, "rear_left_rotor", -7.0F, 7.0F);
      addRotor(frame, "rear_right_rotor", 7.0F, 7.0F);
      frame.m_171599_("camera_mount", CubeListBuilder.m_171558_().m_171514_(30, 13).m_171481_(-1.5F, 1.0F, -4.5F, 3.0F, 2.0F, 3.0F), PartPose.f_171404_);
      frame.m_171599_("camera_lens", CubeListBuilder.m_171558_().m_171514_(42, 13).m_171481_(-1.0F, 1.5F, -5.5F, 2.0F, 1.0F, 1.0F), PartPose.f_171404_);
      frame.m_171599_("skid_left", CubeListBuilder.m_171558_().m_171514_(0, 18).m_171481_(-4.0F, 3.0F, -4.5F, 1.0F, 1.0F, 9.0F), PartPose.f_171404_);
      frame.m_171599_("skid_right", CubeListBuilder.m_171558_().m_171514_(0, 18).m_171481_(3.0F, 3.0F, -4.5F, 1.0F, 1.0F, 9.0F), PartPose.f_171404_);
      frame.m_171599_("leg_left_front", CubeListBuilder.m_171558_().m_171514_(20, 18).m_171481_(-4.0F, 0.0F, -3.0F, 1.0F, 3.0F, 1.0F), PartPose.f_171404_);
      frame.m_171599_("leg_left_rear", CubeListBuilder.m_171558_().m_171514_(20, 18).m_171481_(-4.0F, 0.0F, 2.0F, 1.0F, 3.0F, 1.0F), PartPose.f_171404_);
      frame.m_171599_("leg_right_front", CubeListBuilder.m_171558_().m_171514_(20, 18).m_171481_(3.0F, 0.0F, -3.0F, 1.0F, 3.0F, 1.0F), PartPose.f_171404_);
      frame.m_171599_("leg_right_rear", CubeListBuilder.m_171558_().m_171514_(20, 18).m_171481_(3.0F, 0.0F, 2.0F, 1.0F, 3.0F, 1.0F), PartPose.f_171404_);
      return LayerDefinition.m_171565_(mesh, 64, 32);
   }

   private static CubeListBuilder motorBuilder(int textureX, int textureY) {
      return CubeListBuilder.m_171558_().m_171514_(textureX, textureY).m_171481_(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F);
   }

   private static void addRotor(PartDefinition frame, String name, float x, float z) {
      PartDefinition rotor = frame.m_171599_(
         name, CubeListBuilder.m_171558_().m_171514_(12, 13).m_171481_(-4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F), PartPose.m_171419_(x, -2.5F, z)
      );
      rotor.m_171599_(
         "blade_b",
         CubeListBuilder.m_171558_().m_171514_(12, 13).m_171481_(-4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.0F, 1.5707964F, 0.0F)
      );
   }

   public void setupAnim(DroneEntity drone, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      float partialTick = ageInTicks - drone.f_19797_;
      this.frame.f_104203_ = drone.getLeanForward(partialTick) * 0.2F;
      this.frame.f_104205_ = -drone.getLeanSide(partialTick) * 0.2F;
      float spin = ageInTicks * 2.5F;
      this.frontLeftRotor.f_104204_ = spin;
      this.rearRightRotor.f_104204_ = spin;
      this.frontRightRotor.f_104204_ = -spin;
      this.rearLeftRotor.f_104204_ = -spin;
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.frame.m_104306_(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
