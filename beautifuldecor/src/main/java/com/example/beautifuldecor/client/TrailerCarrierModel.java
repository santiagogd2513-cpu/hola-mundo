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

public class TrailerCarrierModel extends EntityModel<TrailerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "trailer_carrier"), "main");
   private final ModelPart root;
   private final ModelPart legs;
   private final ModelPart rampLow;
   private final ModelPart rampHigh;
   private final ModelPart[] wheels;
   private static final float RAMP_SIGN = -1.0F;

   public TrailerCarrierModel(ModelPart root) {
      this.root = root;
      ModelPart body = root.getChild("body");
      this.legs = body.getChild("legs");
      this.rampLow = body.getChild("ramp_low");
      this.rampHigh = body.getChild("ramp_high");
      this.wheels = new ModelPart[]{body.getChild("wheel_0l"), body.getChild("wheel_0r"), body.getChild("wheel_1l"), body.getChild("wheel_1r")};
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(332, 894)
            .addBox(-3.0F, -17.0F, -3.0F, 6.0F, 3.0F, 6.0F)
            .texOffs(88, 627)
            .addBox(-16.0F, -17.0F, -4.0F, 32.0F, 2.0F, 28.0F)
            .texOffs(96, 0)
            .addBox(-12.0F, -17.0F, 28.0F, 24.0F, 2.0F, 76.0F)
            .texOffs(296, 0)
            .addBox(-12.0F, -17.0F, 104.0F, 24.0F, 2.0F, 76.0F)
            .texOffs(0, 84)
            .addBox(-12.0F, -17.0F, 180.0F, 24.0F, 2.0F, 76.0F)
            .texOffs(132, 916)
            .addBox(-12.0F, -17.0F, 256.0F, 24.0F, 2.0F, 4.0F)
            .texOffs(270, 916)
            .addBox(-18.0F, -9.0F, 203.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(346, 916)
            .addBox(-18.0F, -9.0F, 219.0F, 36.0F, 2.0F, 2.0F)
            .texOffs(272, 593)
            .addBox(14.0F, -19.0F, 196.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(356, 593)
            .addBox(-24.0F, -19.0F, 196.0F, 10.0F, 2.0F, 32.0F)
            .texOffs(88, 916)
            .addBox(12.0F, -9.0F, 229.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(110, 916)
            .addBox(-22.0F, -9.0F, 229.0F, 10.0F, 6.0F, 1.0F)
            .texOffs(188, 916)
            .addBox(14.0F, -21.0F, 259.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(202, 916)
            .addBox(-20.0F, -21.0F, 259.0F, 6.0F, 5.0F, 1.0F)
            .texOffs(356, 894)
            .addBox(-20.0F, -15.0F, 259.0F, 40.0F, 5.0F, 3.0F)
            .texOffs(200, 84)
            .addBox(-20.0F, -19.0F, 196.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(0, 162)
            .addBox(-20.0F, -60.0F, 196.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(208, 162)
            .addBox(-20.0F, -19.0F, 132.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(0, 228)
            .addBox(-20.0F, -60.0F, 132.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(208, 228)
            .addBox(-20.0F, -19.0F, 68.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(0, 294)
            .addBox(-20.0F, -60.0F, 68.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(208, 294)
            .addBox(-20.0F, -19.0F, 4.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(0, 360)
            .addBox(-20.0F, -60.0F, 4.0F, 40.0F, 2.0F, 64.0F)
            .texOffs(416, 739)
            .addBox(20.0F, -22.0F, 237.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 765)
            .addBox(-22.0F, -22.0F, 237.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(54, 659)
            .addBox(20.0F, -22.0F, 213.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(106, 659)
            .addBox(-22.0F, -22.0F, 213.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(50, 765)
            .addBox(20.0F, -22.0F, 190.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(100, 765)
            .addBox(-22.0F, -22.0F, 190.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(150, 765)
            .addBox(20.0F, -22.0F, 167.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(200, 765)
            .addBox(-22.0F, -22.0F, 167.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(250, 765)
            .addBox(20.0F, -22.0F, 144.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(300, 765)
            .addBox(-22.0F, -22.0F, 144.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(158, 659)
            .addBox(20.0F, -22.0F, 120.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(210, 659)
            .addBox(-22.0F, -22.0F, 120.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(350, 765)
            .addBox(20.0F, -22.0F, 97.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(400, 765)
            .addBox(-22.0F, -22.0F, 97.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(450, 765)
            .addBox(20.0F, -22.0F, 74.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 791)
            .addBox(-22.0F, -22.0F, 74.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(50, 791)
            .addBox(20.0F, -22.0F, 51.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(100, 791)
            .addBox(-22.0F, -22.0F, 51.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(262, 659)
            .addBox(20.0F, -22.0F, 27.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(314, 659)
            .addBox(-22.0F, -22.0F, 27.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(150, 791)
            .addBox(20.0F, -22.0F, 4.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(200, 791)
            .addBox(-22.0F, -22.0F, 4.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(250, 791)
            .addBox(20.0F, -63.0F, 237.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(300, 791)
            .addBox(-22.0F, -63.0F, 237.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(366, 659)
            .addBox(20.0F, -63.0F, 213.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(418, 659)
            .addBox(-22.0F, -63.0F, 213.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(350, 791)
            .addBox(20.0F, -63.0F, 190.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(400, 791)
            .addBox(-22.0F, -63.0F, 190.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(450, 791)
            .addBox(20.0F, -63.0F, 167.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 817)
            .addBox(-22.0F, -63.0F, 167.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(50, 817)
            .addBox(20.0F, -63.0F, 144.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(100, 817)
            .addBox(-22.0F, -63.0F, 144.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 686)
            .addBox(20.0F, -63.0F, 120.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(52, 686)
            .addBox(-22.0F, -63.0F, 120.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(150, 817)
            .addBox(20.0F, -63.0F, 97.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(200, 817)
            .addBox(-22.0F, -63.0F, 97.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(250, 817)
            .addBox(20.0F, -63.0F, 74.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(300, 817)
            .addBox(-22.0F, -63.0F, 74.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(350, 817)
            .addBox(20.0F, -63.0F, 51.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(400, 817)
            .addBox(-22.0F, -63.0F, 51.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(104, 686)
            .addBox(20.0F, -63.0F, 27.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(156, 686)
            .addBox(-22.0F, -63.0F, 27.0F, 2.0F, 3.0F, 24.0F)
            .texOffs(450, 817)
            .addBox(20.0F, -63.0F, 4.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 843)
            .addBox(-22.0F, -63.0F, 4.0F, 2.0F, 3.0F, 23.0F)
            .texOffs(0, 0)
            .addBox(20.0F, -100.0F, 5.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(12, 0)
            .addBox(-23.0F, -100.0F, 5.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(24, 0)
            .addBox(20.0F, -100.0F, 83.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(36, 0)
            .addBox(-23.0F, -100.0F, 83.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(48, 0)
            .addBox(20.0F, -100.0F, 161.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(60, 0)
            .addBox(-23.0F, -100.0F, 161.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(72, 0)
            .addBox(20.0F, -100.0F, 255.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(84, 0)
            .addBox(-23.0F, -100.0F, 255.0F, 3.0F, 81.0F, 3.0F)
            .texOffs(208, 686)
            .addBox(20.0F, -101.0F, 237.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(260, 686)
            .addBox(-23.0F, -101.0F, 237.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(208, 627)
            .addBox(20.0F, -101.0F, 213.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(262, 627)
            .addBox(-23.0F, -101.0F, 213.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(312, 686)
            .addBox(20.0F, -101.0F, 190.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(364, 686)
            .addBox(-23.0F, -101.0F, 190.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(416, 686)
            .addBox(20.0F, -101.0F, 167.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(0, 713)
            .addBox(-23.0F, -101.0F, 167.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(52, 713)
            .addBox(20.0F, -101.0F, 144.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(104, 713)
            .addBox(-23.0F, -101.0F, 144.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(316, 627)
            .addBox(20.0F, -101.0F, 120.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(370, 627)
            .addBox(-23.0F, -101.0F, 120.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(156, 713)
            .addBox(20.0F, -101.0F, 97.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(208, 713)
            .addBox(-23.0F, -101.0F, 97.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(260, 713)
            .addBox(20.0F, -101.0F, 74.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(312, 713)
            .addBox(-23.0F, -101.0F, 74.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(364, 713)
            .addBox(20.0F, -101.0F, 51.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(416, 713)
            .addBox(-23.0F, -101.0F, 51.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(424, 627)
            .addBox(20.0F, -101.0F, 27.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(0, 659)
            .addBox(-23.0F, -101.0F, 27.0F, 3.0F, 3.0F, 24.0F)
            .texOffs(0, 739)
            .addBox(20.0F, -101.0F, 4.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(52, 739)
            .addBox(-23.0F, -101.0F, 4.0F, 3.0F, 3.0F, 23.0F)
            .texOffs(0, 916)
            .addBox(-20.0F, -101.0F, 4.0F, 40.0F, 3.0F, 4.0F)
            .texOffs(50, 843)
            .addBox(20.0F, -58.0F, 237.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(100, 843)
            .addBox(-22.0F, -58.0F, 237.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(104, 739)
            .addBox(20.0F, -58.0F, 213.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(156, 739)
            .addBox(-22.0F, -58.0F, 213.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(150, 843)
            .addBox(20.0F, -58.0F, 190.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(200, 843)
            .addBox(-22.0F, -58.0F, 190.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(250, 843)
            .addBox(20.0F, -58.0F, 167.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(300, 843)
            .addBox(-22.0F, -58.0F, 167.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(350, 843)
            .addBox(20.0F, -58.0F, 144.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(400, 843)
            .addBox(-22.0F, -58.0F, 144.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(208, 739)
            .addBox(20.0F, -58.0F, 120.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(260, 739)
            .addBox(-22.0F, -58.0F, 120.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(450, 843)
            .addBox(20.0F, -58.0F, 97.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(0, 869)
            .addBox(-22.0F, -58.0F, 97.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(50, 869)
            .addBox(20.0F, -58.0F, 74.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(100, 869)
            .addBox(-22.0F, -58.0F, 74.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(150, 869)
            .addBox(20.0F, -58.0F, 51.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(200, 869)
            .addBox(-22.0F, -58.0F, 51.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(312, 739)
            .addBox(20.0F, -58.0F, 27.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(364, 739)
            .addBox(-22.0F, -58.0F, 27.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(250, 869)
            .addBox(20.0F, -58.0F, 4.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(300, 869)
            .addBox(-22.0F, -58.0F, 4.0F, 2.0F, 2.0F, 23.0F)
            .texOffs(0, 627)
            .addBox(-20.0F, -88.0F, 4.0F, 40.0F, 28.0F, 4.0F)
            .texOffs(208, 360)
            .addBox(21.0F, -17.0F, 182.0F, 1.0F, 7.0F, 48.0F)
            .texOffs(306, 360)
            .addBox(-22.0F, -17.0F, 182.0F, 1.0F, 7.0F, 48.0F)
            .texOffs(98, 426)
            .addBox(21.0F, -17.0F, 135.0F, 1.0F, 7.0F, 47.0F)
            .texOffs(194, 426)
            .addBox(-22.0F, -17.0F, 135.0F, 1.0F, 7.0F, 47.0F)
            .texOffs(290, 426)
            .addBox(21.0F, -17.0F, 88.0F, 1.0F, 7.0F, 47.0F)
            .texOffs(386, 426)
            .addBox(-22.0F, -17.0F, 88.0F, 1.0F, 7.0F, 47.0F)
            .texOffs(404, 360)
            .addBox(21.0F, -17.0F, 40.0F, 1.0F, 7.0F, 48.0F)
            .texOffs(0, 426)
            .addBox(-22.0F, -17.0F, 40.0F, 1.0F, 7.0F, 48.0F)
            .texOffs(422, 916)
            .addBox(18.0F, -100.0F, 258.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(430, 916)
            .addBox(-20.0F, -100.0F, 258.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(438, 916)
            .addBox(-2.0F, -101.0F, 4.0F, 4.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_0l = p_body.addOrReplaceChild("wheel_0l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 204.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0l_t0 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t0", CubeListBuilder.create().texOffs(350, 869).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t1 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t1",
         CubeListBuilder.create().texOffs(378, 869).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t2 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t2",
         CubeListBuilder.create().texOffs(406, 869).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0l_t3 = p_wheel_0l.addOrReplaceChild(
         "wheel_0l_t3",
         CubeListBuilder.create().texOffs(434, 869).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r = p_body.addOrReplaceChild("wheel_0r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 204.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_0r_t0 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t0", CubeListBuilder.create().texOffs(462, 869).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t1 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t1",
         CubeListBuilder.create().texOffs(0, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t2 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t2",
         CubeListBuilder.create().texOffs(28, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_0r_t3 = p_wheel_0r.addOrReplaceChild(
         "wheel_0r_t3",
         CubeListBuilder.create().texOffs(56, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l = p_body.addOrReplaceChild("wheel_1l", CubeListBuilder.create(), PartPose.offsetAndRotation(18.0F, -8.0F, 220.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1l_t0 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t0", CubeListBuilder.create().texOffs(84, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t1 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t1",
         CubeListBuilder.create().texOffs(112, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t2 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t2",
         CubeListBuilder.create().texOffs(140, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1l_t3 = p_wheel_1l.addOrReplaceChild(
         "wheel_1l_t3",
         CubeListBuilder.create().texOffs(168, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r = p_body.addOrReplaceChild("wheel_1r", CubeListBuilder.create(), PartPose.offsetAndRotation(-18.0F, -8.0F, 220.0F, 0.4F, 0.0F, 0.0F));
      PartDefinition p_wheel_1r_t0 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t0", CubeListBuilder.create().texOffs(196, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t1 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t1",
         CubeListBuilder.create().texOffs(224, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t2 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t2",
         CubeListBuilder.create().texOffs(252, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_1r_t3 = p_wheel_1r.addOrReplaceChild(
         "wheel_1r_t3",
         CubeListBuilder.create().texOffs(280, 894).addBox(-4.0F, -8.0F, -3.0F, 8.0F, 16.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_legs = p_body.addOrReplaceChild(
         "legs",
         CubeListBuilder.create()
            .texOffs(308, 894)
            .addBox(12.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(320, 894)
            .addBox(-15.0F, -15.0F, 37.0F, 3.0F, 15.0F, 3.0F)
            .texOffs(442, 894)
            .addBox(10.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(470, 894)
            .addBox(-17.0F, -1.0F, 35.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(216, 916)
            .addBox(-12.0F, -11.0F, 37.0F, 24.0F, 2.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_ramp_low = p_body.addOrReplaceChild(
         "ramp_low",
         CubeListBuilder.create()
            .texOffs(0, 593)
            .addBox(-18.0F, 0.0F, 32.0F, 36.0F, 2.0F, 32.0F)
            .texOffs(136, 593)
            .addBox(-18.0F, 0.0F, 0.0F, 36.0F, 2.0F, 32.0F)
            .texOffs(140, 557)
            .addBox(18.0F, -2.0F, 32.0F, 2.0F, 4.0F, 32.0F)
            .texOffs(208, 557)
            .addBox(-20.0F, -2.0F, 32.0F, 2.0F, 4.0F, 32.0F)
            .texOffs(276, 557)
            .addBox(18.0F, -2.0F, 0.0F, 2.0F, 4.0F, 32.0F)
            .texOffs(344, 557)
            .addBox(-20.0F, -2.0F, 0.0F, 2.0F, 4.0F, 32.0F),
         PartPose.offset(0.0F, -19.0F, 260.0F)
      );
      PartDefinition p_ramp_high = p_body.addOrReplaceChild(
         "ramp_high",
         CubeListBuilder.create()
            .texOffs(72, 519)
            .addBox(-18.0F, 0.0F, 102.0F, 36.0F, 2.0F, 34.0F)
            .texOffs(212, 519)
            .addBox(-18.0F, 0.0F, 68.0F, 36.0F, 2.0F, 34.0F)
            .texOffs(352, 519)
            .addBox(-18.0F, 0.0F, 34.0F, 36.0F, 2.0F, 34.0F)
            .texOffs(0, 557)
            .addBox(-18.0F, 0.0F, 0.0F, 36.0F, 2.0F, 34.0F)
            .texOffs(0, 481)
            .addBox(18.0F, -2.0F, 102.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(72, 481)
            .addBox(-20.0F, -2.0F, 102.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(144, 481)
            .addBox(18.0F, -2.0F, 68.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(216, 481)
            .addBox(-20.0F, -2.0F, 68.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(288, 481)
            .addBox(18.0F, -2.0F, 34.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(360, 481)
            .addBox(-20.0F, -2.0F, 34.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(432, 481)
            .addBox(18.0F, -2.0F, 0.0F, 2.0F, 4.0F, 34.0F)
            .texOffs(0, 519)
            .addBox(-20.0F, -2.0F, 0.0F, 2.0F, 4.0F, 34.0F),
         PartPose.offset(0.0F, -60.0F, 260.0F)
      );
      return LayerDefinition.create(mesh, 512, 960);
   }

   public void pose(float wheelRot, boolean legsDown, float lowAngle, float highAngle) {
      this.rampLow.xRot = -1.0F * lowAngle;
      this.rampHigh.xRot = -1.0F * highAngle;

      for (ModelPart wheel : this.wheels) {
         wheel.xRot = wheelRot;
      }

      this.legs.visible = legsDown;
   }

   public void setupAnim(TrailerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
