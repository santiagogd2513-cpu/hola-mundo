package com.example.beautifuldecor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public final class CranePartsModel {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "ford_f150_crane"), "main");
   private final ModelPart rig;
   private final ModelPart beacon;

   public CranePartsModel(ModelPart root) {
      this.rig = root.m_171324_("rig");
      this.beacon = root.m_171324_("beacon");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      root.m_171599_(
         "rig",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 26)
            .m_171481_(-10.0F, -15.0F, 14.0F, 20.0F, 3.0F, 19.0F)
            .m_171514_(78, 26)
            .m_171481_(-5.0F, -22.0F, 19.0F, 10.0F, 7.0F, 12.0F)
            .m_171514_(0, 48)
            .m_171481_(-2.0F, -34.0F, 22.0F, 4.0F, 12.0F, 4.0F)
            .m_171514_(0, 0)
            .m_171481_(-2.0F, -35.0F, 22.0F, 4.0F, 3.0F, 23.0F)
            .m_171514_(16, 48)
            .m_171481_(-1.0F, -32.0F, 44.0F, 2.0F, 10.0F, 1.0F)
            .m_171514_(22, 48)
            .m_171481_(-2.0F, -22.0F, 43.0F, 4.0F, 5.0F, 4.0F)
            .m_171514_(38, 48)
            .m_171481_(-7.0F, -19.0F, 31.0F, 14.0F, 4.0F, 4.0F)
            .m_171514_(90, 48)
            .m_171481_(-2.0F, -33.0F, -2.0F, 4.0F, 1.0F, 4.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      root.m_171599_(
         "beacon", CubeListBuilder.m_171558_().m_171514_(74, 48).m_171481_(-2.0F, -36.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 128, 64);
   }

   public void renderAll(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
      this.rig.f_104207_ = true;
      this.beacon.f_104207_ = true;
      this.rig.m_104301_(poseStack, buffer, packedLight, packedOverlay);
      this.beacon.m_104301_(poseStack, buffer, packedLight, packedOverlay);
   }

   public void renderBeacon(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
      this.beacon.m_104301_(poseStack, buffer, packedLight, packedOverlay);
   }
}
