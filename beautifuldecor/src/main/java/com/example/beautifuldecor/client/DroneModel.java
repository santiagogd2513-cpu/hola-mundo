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
      this.frame = root.getChild("frame");
      this.frontLeftRotor = this.frame.getChild("front_left_rotor");
      this.frontRightRotor = this.frame.getChild("front_right_rotor");
      this.rearLeftRotor = this.frame.getChild("rear_left_rotor");
      this.rearRightRotor = this.frame.getChild("rear_right_rotor");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create(), PartPose.offset(0.0F, 20.0F, 0.0F));
      frame.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F), PartPose.ZERO);
      frame.addOrReplaceChild("top_shell", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
      frame.addOrReplaceChild("battery", CubeListBuilder.create().texOffs(40, 0).addBox(-2.0F, 1.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
      frame.addOrReplaceChild("antenna", CubeListBuilder.create().texOffs(48, 13).addBox(1.0F, -5.0F, 1.0F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
      frame.addOrReplaceChild(
         "arm_a",
         CubeListBuilder.create().texOffs(0, 8).addBox(-10.0F, -0.5F, -1.0F, 20.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7853982F, 0.0F)
      );
      frame.addOrReplaceChild(
         "arm_b",
         CubeListBuilder.create().texOffs(0, 8).addBox(-10.0F, -0.5F, -1.0F, 20.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7853982F, 0.0F)
      );
      frame.addOrReplaceChild("front_left_motor", motorBuilder(44, 8), PartPose.offset(-7.0F, -1.0F, -7.0F));
      frame.addOrReplaceChild("front_right_motor", motorBuilder(44, 8), PartPose.offset(7.0F, -1.0F, -7.0F));
      frame.addOrReplaceChild("rear_left_motor", motorBuilder(0, 13), PartPose.offset(-7.0F, -1.0F, 7.0F));
      frame.addOrReplaceChild("rear_right_motor", motorBuilder(0, 13), PartPose.offset(7.0F, -1.0F, 7.0F));
      addRotor(frame, "front_left_rotor", -7.0F, -7.0F);
      addRotor(frame, "front_right_rotor", 7.0F, -7.0F);
      addRotor(frame, "rear_left_rotor", -7.0F, 7.0F);
      addRotor(frame, "rear_right_rotor", 7.0F, 7.0F);
      frame.addOrReplaceChild("camera_mount", CubeListBuilder.create().texOffs(30, 13).addBox(-1.5F, 1.0F, -4.5F, 3.0F, 2.0F, 3.0F), PartPose.ZERO);
      frame.addOrReplaceChild("camera_lens", CubeListBuilder.create().texOffs(42, 13).addBox(-1.0F, 1.5F, -5.5F, 2.0F, 1.0F, 1.0F), PartPose.ZERO);
      frame.addOrReplaceChild("skid_left", CubeListBuilder.create().texOffs(0, 18).addBox(-4.0F, 3.0F, -4.5F, 1.0F, 1.0F, 9.0F), PartPose.ZERO);
      frame.addOrReplaceChild("skid_right", CubeListBuilder.create().texOffs(0, 18).addBox(3.0F, 3.0F, -4.5F, 1.0F, 1.0F, 9.0F), PartPose.ZERO);
      frame.addOrReplaceChild("leg_left_front", CubeListBuilder.create().texOffs(20, 18).addBox(-4.0F, 0.0F, -3.0F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
      frame.addOrReplaceChild("leg_left_rear", CubeListBuilder.create().texOffs(20, 18).addBox(-4.0F, 0.0F, 2.0F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
      frame.addOrReplaceChild("leg_right_front", CubeListBuilder.create().texOffs(20, 18).addBox(3.0F, 0.0F, -3.0F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
      frame.addOrReplaceChild("leg_right_rear", CubeListBuilder.create().texOffs(20, 18).addBox(3.0F, 0.0F, 2.0F, 1.0F, 3.0F, 1.0F), PartPose.ZERO);
      return LayerDefinition.create(mesh, 64, 32);
   }

   private static CubeListBuilder motorBuilder(int textureX, int textureY) {
      return CubeListBuilder.create().texOffs(textureX, textureY).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F);
   }

   private static void addRotor(PartDefinition frame, String name, float x, float z) {
      PartDefinition rotor = frame.addOrReplaceChild(
         name, CubeListBuilder.create().texOffs(12, 13).addBox(-4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F), PartPose.offset(x, -2.5F, z)
      );
      rotor.addOrReplaceChild(
         "blade_b",
         CubeListBuilder.create().texOffs(12, 13).addBox(-4.0F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5707964F, 0.0F)
      );
   }

   public void setupAnim(DroneEntity drone, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      float partialTick = ageInTicks - drone.tickCount;
      this.frame.xRot = drone.getLeanForward(partialTick) * 0.2F;
      this.frame.zRot = -drone.getLeanSide(partialTick) * 0.2F;
      float spin = ageInTicks * 2.5F;
      this.frontLeftRotor.yRot = spin;
      this.rearRightRotor.yRot = spin;
      this.frontRightRotor.yRot = -spin;
      this.rearLeftRotor.yRot = -spin;
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.frame.render(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
