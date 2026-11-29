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
      this.rig = root.getChild("rig");
      this.beacon = root.getChild("beacon");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      root.addOrReplaceChild(
         "rig",
         CubeListBuilder.create()
            .texOffs(0, 26)
            .addBox(-10.0F, -15.0F, 14.0F, 20.0F, 3.0F, 19.0F)
            .texOffs(78, 26)
            .addBox(-5.0F, -22.0F, 19.0F, 10.0F, 7.0F, 12.0F)
            .texOffs(0, 48)
            .addBox(-2.0F, -34.0F, 22.0F, 4.0F, 12.0F, 4.0F)
            .texOffs(0, 0)
            .addBox(-2.0F, -35.0F, 22.0F, 4.0F, 3.0F, 23.0F)
            .texOffs(16, 48)
            .addBox(-1.0F, -32.0F, 44.0F, 2.0F, 10.0F, 1.0F)
            .texOffs(22, 48)
            .addBox(-2.0F, -22.0F, 43.0F, 4.0F, 5.0F, 4.0F)
            .texOffs(38, 48)
            .addBox(-7.0F, -19.0F, 31.0F, 14.0F, 4.0F, 4.0F)
            .texOffs(90, 48)
            .addBox(-2.0F, -33.0F, -2.0F, 4.0F, 1.0F, 4.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "beacon", CubeListBuilder.create().texOffs(74, 48).addBox(-2.0F, -36.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 128, 64);
   }

   public void renderAll(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
      this.rig.visible = true;
      this.beacon.visible = true;
      this.rig.render(poseStack, buffer, packedLight, packedOverlay);
      this.beacon.render(poseStack, buffer, packedLight, packedOverlay);
   }

   public void renderBeacon(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
      this.beacon.render(poseStack, buffer, packedLight, packedOverlay);
   }
}
