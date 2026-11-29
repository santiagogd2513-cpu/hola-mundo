package com.example.beautifuldecor.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public final class SecurityCameraModel {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation("beautifuldecor", "security_camera"), "main");

   private SecurityCameraModel() {
   }

   public static LayerDefinition createLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      root.m_171599_(
         "head",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F)
            .m_171514_(0, 14)
            .m_171481_(-2.5F, -3.0F, -5.5F, 5.0F, 1.0F, 11.0F)
            .m_171514_(0, 26)
            .m_171481_(-1.5F, -1.5F, -5.6F, 3.0F, 3.0F, 1.0F)
            .m_171514_(12, 26)
            .m_171481_(-1.5F, -1.5F, 5.0F, 3.0F, 3.0F, 2.0F),
         PartPose.f_171404_
      );
      return LayerDefinition.m_171565_(mesh, 32, 32);
   }

   public static ModelPart head(ModelPart root) {
      return root.m_171324_("head");
   }
}
