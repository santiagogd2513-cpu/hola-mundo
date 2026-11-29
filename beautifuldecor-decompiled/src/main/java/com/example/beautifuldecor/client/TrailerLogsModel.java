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

public class TrailerLogsModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_logs"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerLogsModel(ModelPart root) {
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
            .m_171514_(164, 232)
            .m_171481_(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .m_171514_(84, 198)
            .m_171481_(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 72.0F)
            .m_171514_(192, 0)
            .m_171481_(-12.0F, -17.0F, 100.0F, 24.0F, 2.0F, 72.0F)
            .m_171514_(0, 254)
            .m_171481_(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(76, 254)
            .m_171481_(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(368, 136)
            .m_171481_(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(0, 198)
            .m_171481_(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(330, 232)
            .m_171481_(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(352, 232)
            .m_171481_(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(374, 232)
            .m_171481_(14.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(388, 232)
            .m_171481_(-20.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(188, 232)
            .m_171481_(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .m_171514_(0, 74)
            .m_171481_(-20.0F, -19.0F, 124.0F, 40.0F, 2.0F, 60.0F)
            .m_171514_(200, 74)
            .m_171481_(-20.0F, -19.0F, 64.0F, 40.0F, 2.0F, 60.0F)
            .m_171514_(0, 136)
            .m_171481_(-20.0F, -19.0F, 4.0F, 40.0F, 2.0F, 60.0F)
            .m_171514_(200, 136)
            .m_171481_(-20.0F, -60.0F, 4.0F, 40.0F, 41.0F, 4.0F)
            .m_171514_(288, 136)
            .m_171481_(20.0F, -56.0F, 21.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(298, 136)
            .m_171481_(-22.0F, -56.0F, 21.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(308, 136)
            .m_171481_(20.0F, -56.0F, 69.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(318, 136)
            .m_171481_(-22.0F, -56.0F, 69.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(328, 136)
            .m_171481_(20.0F, -56.0F, 117.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(338, 136)
            .m_171481_(-22.0F, -56.0F, 117.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(348, 136)
            .m_171481_(20.0F, -56.0F, 165.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(358, 136)
            .m_171481_(-22.0F, -56.0F, 165.0F, 2.0F, 37.0F, 3.0F)
            .m_171514_(152, 254)
            .m_171481_(18.0F, -22.0F, 183.0F, 2.0F, 3.0F, 1.0F)
            .m_171514_(158, 254)
            .m_171481_(-20.0F, -22.0F, 183.0F, 2.0F, 3.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.m_171599_("wheel_0l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.m_171599_(
         "wheel_0l_t0", CubeListBuilder.m_171558_().m_171514_(204, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.m_171599_(
         "wheel_0l_t1",
         CubeListBuilder.m_171558_().m_171514_(232, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.m_171599_(
         "wheel_0l_t2",
         CubeListBuilder.m_171558_().m_171514_(260, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.m_171599_(
         "wheel_0l_t3",
         CubeListBuilder.m_171558_().m_171514_(288, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.m_171599_("wheel_0r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.m_171599_(
         "wheel_0r_t0", CubeListBuilder.m_171558_().m_171514_(316, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.m_171599_(
         "wheel_0r_t1",
         CubeListBuilder.m_171558_().m_171514_(344, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.m_171599_(
         "wheel_0r_t2",
         CubeListBuilder.m_171558_().m_171514_(372, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.m_171599_(
         "wheel_0r_t3",
         CubeListBuilder.m_171558_().m_171514_(400, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.m_171599_("wheel_1l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.m_171599_(
         "wheel_1l_t0", CubeListBuilder.m_171558_().m_171514_(428, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.m_171599_(
         "wheel_1l_t1",
         CubeListBuilder.m_171558_().m_171514_(456, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.m_171599_(
         "wheel_1l_t2",
         CubeListBuilder.m_171558_().m_171514_(484, 198).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.m_171599_(
         "wheel_1l_t3",
         CubeListBuilder.m_171558_().m_171514_(0, 232).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.m_171599_("wheel_1r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.m_171599_(
         "wheel_1r_t0", CubeListBuilder.m_171558_().m_171514_(28, 232).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.m_171599_(
         "wheel_1r_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 232).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.m_171599_(
         "wheel_1r_t2",
         CubeListBuilder.m_171558_().m_171514_(84, 232).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.m_171599_(
         "wheel_1r_t3",
         CubeListBuilder.m_171558_().m_171514_(112, 232).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.m_171599_(
         "legs",
         CubeListBuilder.m_171558_()
            .m_171514_(140, 232)
            .m_171481_(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(152, 232)
            .m_171481_(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(274, 232)
            .m_171481_(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(302, 232)
            .m_171481_(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(402, 232)
            .m_171481_(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 512, 288);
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
