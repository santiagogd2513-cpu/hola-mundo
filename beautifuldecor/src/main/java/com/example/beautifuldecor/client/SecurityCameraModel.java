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
      PartDefinition root = mesh.getRoot();
      root.addOrReplaceChild(
         "head",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F)
            .texOffs(0, 14)
            .addBox(-2.5F, -3.0F, -5.5F, 5.0F, 1.0F, 11.0F)
            .texOffs(0, 26)
            .addBox(-1.5F, -1.5F, -5.6F, 3.0F, 3.0F, 1.0F)
            .texOffs(12, 26)
            .addBox(-1.5F, -1.5F, 5.0F, 3.0F, 3.0F, 2.0F),
         PartPose.ZERO
      );
      return LayerDefinition.create(mesh, 32, 32);
   }

   public static ModelPart head(ModelPart root) {
      return root.getChild("head");
   }
}
