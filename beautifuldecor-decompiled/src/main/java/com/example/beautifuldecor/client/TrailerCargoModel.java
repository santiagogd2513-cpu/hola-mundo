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

public class TrailerCargoModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_cargo"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart[] wheels;

   public TrailerCargoModel(ModelPart root) {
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
            .m_171514_(444, 407)
            .m_171481_(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .m_171514_(360, 333)
            .m_171481_(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .m_171514_(200, 229)
            .m_171481_(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 72.0F)
            .m_171514_(0, 333)
            .m_171481_(-12.0F, -17.0F, 100.0F, 24.0F, 2.0F, 72.0F)
            .m_171514_(268, 429)
            .m_171481_(-18.0F, -9.0F, 151.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(344, 429)
            .m_171481_(-18.0F, -9.0F, 167.0F, 36.0F, 2.0F, 2.0F)
            .m_171514_(192, 333)
            .m_171481_(14.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(276, 333)
            .m_171481_(-24.0F, -19.0F, 144.0F, 10.0F, 2.0F, 32.0F)
            .m_171514_(142, 429)
            .m_171481_(12.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(164, 429)
            .m_171481_(-22.0F, -9.0F, 177.0F, 10.0F, 6.0F, 1.0F)
            .m_171514_(186, 429)
            .m_171481_(14.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(200, 429)
            .m_171481_(-20.0F, -21.0F, 183.0F, 6.0F, 5.0F, 1.0F)
            .m_171514_(0, 429)
            .m_171481_(-20.0F, -15.0F, 183.0F, 40.0F, 5.0F, 3.0F)
            .m_171514_(0, 125)
            .m_171481_(-20.0F, -61.0F, 124.0F, 40.0F, 44.0F, 60.0F)
            .m_171514_(200, 125)
            .m_171481_(-20.0F, -61.0F, 64.0F, 40.0F, 44.0F, 60.0F)
            .m_171514_(0, 229)
            .m_171481_(-20.0F, -61.0F, 4.0F, 40.0F, 44.0F, 60.0F)
            .m_171514_(0, 0)
            .m_171481_(20.0F, -17.0F, 30.0F, 1.0F, 5.0F, 120.0F)
            .m_171514_(242, 0)
            .m_171481_(-21.0F, -17.0F, 30.0F, 1.0F, 5.0F, 120.0F)
            .m_171514_(420, 429)
            .m_171481_(18.0F, -60.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(428, 429)
            .m_171481_(-20.0F, -60.0F, 181.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(436, 429)
            .m_171481_(-2.0F, -61.0F, 4.0F, 4.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.m_171599_("wheel_0l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.m_171599_(
         "wheel_0l_t0", CubeListBuilder.m_171558_().m_171514_(480, 333).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.m_171599_(
         "wheel_0l_t1",
         CubeListBuilder.m_171558_().m_171514_(0, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.m_171599_(
         "wheel_0l_t2",
         CubeListBuilder.m_171558_().m_171514_(28, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.m_171599_(
         "wheel_0l_t3",
         CubeListBuilder.m_171558_().m_171514_(56, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.m_171599_("wheel_0r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 152.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.m_171599_(
         "wheel_0r_t0", CubeListBuilder.m_171558_().m_171514_(84, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.m_171599_(
         "wheel_0r_t1",
         CubeListBuilder.m_171558_().m_171514_(112, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.m_171599_(
         "wheel_0r_t2",
         CubeListBuilder.m_171558_().m_171514_(140, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.m_171599_(
         "wheel_0r_t3",
         CubeListBuilder.m_171558_().m_171514_(168, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.m_171599_("wheel_1l", CubeListBuilder.m_171558_(), PartPose.m_171423_(18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.m_171599_(
         "wheel_1l_t0", CubeListBuilder.m_171558_().m_171514_(196, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.m_171599_(
         "wheel_1l_t1",
         CubeListBuilder.m_171558_().m_171514_(224, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.m_171599_(
         "wheel_1l_t2",
         CubeListBuilder.m_171558_().m_171514_(252, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.m_171599_(
         "wheel_1l_t3",
         CubeListBuilder.m_171558_().m_171514_(280, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.m_171599_("wheel_1r", CubeListBuilder.m_171558_(), PartPose.m_171423_(-18.0F, -8.0F, 168.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.m_171599_(
         "wheel_1r_t0", CubeListBuilder.m_171558_().m_171514_(308, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.m_171599_(
         "wheel_1r_t1",
         CubeListBuilder.m_171558_().m_171514_(336, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.m_171599_(
         "wheel_1r_t2",
         CubeListBuilder.m_171558_().m_171514_(364, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.m_171599_(
         "wheel_1r_t3",
         CubeListBuilder.m_171558_().m_171514_(392, 407).m_171481_(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.m_171599_(
         "legs",
         CubeListBuilder.m_171558_()
            .m_171514_(420, 407)
            .m_171481_(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(432, 407)
            .m_171481_(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .m_171514_(86, 429)
            .m_171481_(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(114, 429)
            .m_171481_(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(214, 429)
            .m_171481_(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 512, 448);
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
