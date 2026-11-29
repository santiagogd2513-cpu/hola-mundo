package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrailerEntity;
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

public class TrailerTankModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_tank"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerTankModel(ModelPart root) {
      this.root = root;
      ModelPart body = root.m_171324_("body");
      this.legs = body.m_171324_("legs");
      this.wheels = new ModelPart[]{body.m_171324_("wheel_0l"), body.m_171324_("wheel_0r"), body.m_171324_("wheel_1l"), body.m_171324_("wheel_1r")};
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(280, 538)
            .m_171481_(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .m_171514_(84, 504)
            .m_171481_(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 76.0F)
            .m_171514_(200, 0)
            .m_171481_(-12.0F, -17.0F, 104.0F, 24.0F, 2.0F, 76.0F)
            .m_171514_(0, 560)
            .m_171481_(-12.0F, -17.0F, 180.0F, 24.0F, 2.0F, 4.0F)
            .m_171514_(138, 560)
            .m_171481_(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(214, 560)
            .m_171481_(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(384, 433)
            .m_171481_(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(0, 504)
            .m_171481_(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(446, 538)
            .m_171481_(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(468, 538)
            .m_171481_(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(56, 560)
            .m_171481_(8.0F, -22.0F, 189.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(70, 560)
            .m_171481_(-14.0F, -22.0F, 189.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(304, 538)
            .m_171481_(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .m_171514_(360, 560)
            .m_171481_(-3.0F, -56.0F, 174.0F, 6.0F, 1.0F, 2.0F)
            .m_171514_(290, 560)
            .m_171481_(-3.0F, -56.0F, 118.0F, 6.0F, 1.0F, 3.0F)
            .m_171514_(308, 560)
            .m_171481_(-3.0F, -56.0F, 62.0F, 6.0F, 1.0F, 3.0F)
            .m_171514_(326, 560)
            .m_171481_(-3.0F, -56.0F, 6.0F, 6.0F, 1.0F, 3.0F)
            .m_171514_(208, 538)
            .m_171481_(-5.0F, -58.0F, 90.0F, 10.0F, 3.0F, 10.0F)
            .m_171514_(248, 538)
            .m_171481_(-4.0F, -59.0F, 91.0F, 8.0F, 1.0F, 8.0F)
            .m_171514_(164, 538)
            .m_171481_(-8.0F, -27.0F, 184.0F, 16.0F, 10.0F, 6.0F)
            .m_171514_(368, 433)
            .m_171481_(19.0F, -50.0F, 148.0F, 2.0F, 33.0F, 2.0F)
            .m_171514_(376, 433)
            .m_171481_(-21.0F, -50.0F, 148.0F, 2.0F, 33.0F, 2.0F)
            .m_171514_(344, 560)
            .m_171481_(18.0F, -38.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(352, 560)
            .m_171481_(-20.0F, -38.0F, 181.0F, 2.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.m_171599_("wheel_0l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.m_171599_(
         "wheel_0l_t0", CubeListBuilder.m_171558_().m_171514_(204, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.m_171599_(
         "wheel_0l_t1",
         CubeListBuilder.m_171558_().m_171514_(232, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.m_171599_(
         "wheel_0l_t2",
         CubeListBuilder.m_171558_().m_171514_(260, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.m_171599_(
         "wheel_0l_t3",
         CubeListBuilder.m_171558_().m_171514_(288, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.m_171599_("wheel_0r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.m_171599_(
         "wheel_0r_t0", CubeListBuilder.m_171558_().m_171514_(316, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.m_171599_(
         "wheel_0r_t1",
         CubeListBuilder.m_171558_().m_171514_(344, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.m_171599_(
         "wheel_0r_t2",
         CubeListBuilder.m_171558_().m_171514_(372, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.m_171599_(
         "wheel_0r_t3",
         CubeListBuilder.m_171558_().m_171514_(400, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.m_171599_("wheel_1l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.m_171599_(
         "wheel_1l_t0", CubeListBuilder.m_171558_().m_171514_(428, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.m_171599_(
         "wheel_1l_t1",
         CubeListBuilder.m_171558_().m_171514_(456, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.m_171599_(
         "wheel_1l_t2",
         CubeListBuilder.m_171558_().m_171514_(484, 504).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.m_171599_(
         "wheel_1l_t3",
         CubeListBuilder.m_171558_().m_171514_(0, 538).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.m_171599_("wheel_1r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.m_171599_(
         "wheel_1r_t0", CubeListBuilder.m_171558_().m_171514_(28, 538).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.m_171599_(
         "wheel_1r_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 538).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.m_171599_(
         "wheel_1r_t2",
         CubeListBuilder.m_171558_().m_171514_(84, 538).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.m_171599_(
         "wheel_1r_t3",
         CubeListBuilder.m_171558_().m_171514_(112, 538).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.m_171599_(
         "legs",
         CubeListBuilder.m_171558_()
            .m_171514_(140, 538)
            .m_171481_(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(152, 538)
            .m_171481_(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(390, 538)
            .m_171481_(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(418, 538)
            .m_171481_(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(84, 560)
            .m_171481_(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_tank_0_0 = p_body.m_171599_(
         "tank_0_0",
         CubeListBuilder.m_171558_().m_171514_(0, 78).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171419_(0.0F, -36.0F, 148.0F)
      );
      PartDefinition p_tank_0_1 = p_body.m_171599_(
         "tank_0_1",
         CubeListBuilder.m_171558_().m_171514_(184, 78).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_0_2 = p_body.m_171599_(
         "tank_0_2",
         CubeListBuilder.m_171558_().m_171514_(0, 149).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_0_3 = p_body.m_171599_(
         "tank_0_3",
         CubeListBuilder.m_171558_().m_171514_(184, 149).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 148.0F, 0.0F, 0.0F, 2.356F)
      );
      PartDefinition p_tank_1_0 = p_body.m_171599_(
         "tank_1_0",
         CubeListBuilder.m_171558_().m_171514_(0, 220).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171419_(0.0F, -36.0F, 92.0F)
      );
      PartDefinition p_tank_1_1 = p_body.m_171599_(
         "tank_1_1",
         CubeListBuilder.m_171558_().m_171514_(184, 220).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_1_2 = p_body.m_171599_(
         "tank_1_2",
         CubeListBuilder.m_171558_().m_171514_(0, 291).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_1_3 = p_body.m_171599_(
         "tank_1_3",
         CubeListBuilder.m_171558_().m_171514_(184, 291).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 92.0F, 0.0F, 0.0F, 2.356F)
      );
      PartDefinition p_tank_2_0 = p_body.m_171599_(
         "tank_2_0",
         CubeListBuilder.m_171558_().m_171514_(0, 362).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171419_(0.0F, -36.0F, 36.0F)
      );
      PartDefinition p_tank_2_1 = p_body.m_171599_(
         "tank_2_1",
         CubeListBuilder.m_171558_().m_171514_(184, 362).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 0.785F)
      );
      PartDefinition p_tank_2_2 = p_body.m_171599_(
         "tank_2_2",
         CubeListBuilder.m_171558_().m_171514_(0, 433).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 1.571F)
      );
      PartDefinition p_tank_2_3 = p_body.m_171599_(
         "tank_2_3",
         CubeListBuilder.m_171558_().m_171514_(184, 433).m_171481_(-18.0F, -7.5F, -28.0F, 36.0F, 15.0F, 56.0F),
         PartPose.m_171423_(0.0F, -36.0F, 36.0F, 0.0F, 0.0F, 2.356F)
      );
      return LayerDefinition.m_171565_(mesh, 512, 576);
   }

   public void pose(float wheelRot, boolean legsDown) {
      for (ModelPart wheel : this.wheels) {
         wheel.f_104203_ = wheelRot;
      }

      this.legs.f_104207_ = legsDown;
   }

   public void setupAnim(TrailerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
