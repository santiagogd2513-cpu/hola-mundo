package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.RcCarEntity;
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

public class RcCarModel extends EntityModel<RcCarEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "rc_car"), "main");
   private final ModelPart root;
   private final ModelPart wheelFl;
   private final ModelPart wheelFr;
   private final ModelPart wheelRl;
   private final ModelPart wheelRr;
   private final ModelPart steerL;
   private final ModelPart steerR;

   public RcCarModel(ModelPart root) {
      this.root = root;
      ModelPart body = root.m_171324_("body");
      this.steerL = body.m_171324_("steer_l");
      this.steerR = body.m_171324_("steer_r");
      this.wheelFl = this.steerL.m_171324_("wheel_fl");
      this.wheelFr = this.steerR.m_171324_("wheel_fr");
      this.wheelRl = body.m_171324_("wheel_rl");
      this.wheelRr = body.m_171324_("wheel_rr");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-6.0F, -2.0F, -14.0F, 12.0F, 1.0F, 28.0F)
            .m_171514_(0, 76)
            .m_171481_(-6.0F, -1.0F, -16.0F, 12.0F, 1.0F, 3.0F)
            .m_171514_(50, 69)
            .m_171481_(-5.0F, -1.0F, 12.0F, 10.0F, 1.0F, 4.0F)
            .m_171514_(72, 76)
            .m_171481_(1.0F, -4.0F, 16.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(78, 76)
            .m_171481_(-3.0F, -4.0F, 16.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(58, 46)
            .m_171481_(-6.0F, -5.0F, 12.0F, 12.0F, 3.0F, 4.0F)
            .m_171514_(50, 29)
            .m_171481_(-4.5F, -6.0F, 6.0F, 9.0F, 4.0F, 6.0F)
            .m_171514_(0, 29)
            .m_171481_(-6.0F, -6.0F, -7.0F, 12.0F, 4.0F, 13.0F)
            .m_171514_(80, 29)
            .m_171481_(-4.5F, -5.0F, -13.0F, 9.0F, 3.0F, 6.0F)
            .m_171514_(20, 69)
            .m_171481_(-6.0F, -4.0F, -16.0F, 12.0F, 3.0F, 3.0F)
            .m_171514_(28, 55)
            .m_171481_(4.5F, -6.0F, 6.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(46, 55)
            .m_171481_(4.5F, -6.0F, -13.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(64, 55)
            .m_171481_(-7.5F, -6.0F, 6.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(82, 55)
            .m_171481_(-7.5F, -6.0F, -13.0F, 3.0F, 1.0F, 6.0F)
            .m_171514_(0, 46)
            .m_171481_(-4.0F, -8.0F, -1.0F, 8.0F, 2.0F, 7.0F)
            .m_171514_(30, 46)
            .m_171481_(-3.5F, -9.0F, -1.0F, 7.0F, 1.0F, 7.0F)
            .m_171514_(84, 76)
            .m_171481_(4.0F, -8.0F, -3.0F, 2.0F, 1.0F, 1.0F)
            .m_171514_(90, 76)
            .m_171481_(-6.0F, -8.0F, -3.0F, 2.0F, 1.0F, 1.0F)
            .m_171514_(30, 76)
            .m_171481_(-4.0F, -7.0F, -4.0F, 8.0F, 1.0F, 3.0F)
            .m_171514_(78, 69)
            .m_171481_(-4.0F, -7.0F, 6.0F, 8.0F, 1.0F, 4.0F)
            .m_171514_(52, 76)
            .m_171481_(-4.0F, -8.0F, 6.0F, 8.0F, 1.0F, 2.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(6.0F, -2.5F, 9.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(100, 55).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(110, 55).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(0, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(10, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(6.0F, -2.5F, -10.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(20, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(30, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(40, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(50, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-6.0F, -2.5F, 9.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(60, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(70, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(80, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(90, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-6.0F, -2.5F, -10.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(100, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(110, 62).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(0, 69).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(10, 69).m_171481_(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_windshield = p_body.m_171599_(
         "windshield",
         CubeListBuilder.m_171558_().m_171514_(90, 46).m_171481_(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
         PartPose.m_171423_(0.0F, -7.2F, -3.0F, 0.393F, 0.0F, 0.0F)
      );
      PartDefinition p_engine_cover = p_body.m_171599_(
         "engine_cover",
         CubeListBuilder.m_171558_().m_171514_(0, 55).m_171481_(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
         PartPose.m_171423_(0.0F, -7.2F, 9.0F, -0.393F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 128, 128);
   }

   public void pose(float wheelRot, float steerRot) {
      this.wheelFl.f_104203_ = wheelRot;
      this.wheelFr.f_104203_ = wheelRot;
      this.wheelRl.f_104203_ = wheelRot;
      this.wheelRr.f_104203_ = wheelRot;
      this.steerL.f_104204_ = steerRot;
      this.steerR.f_104204_ = steerRot;
   }

   public void setupAnim(RcCarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
