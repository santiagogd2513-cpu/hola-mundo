package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.BicycleEntity;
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

public class BicycleModel extends EntityModel<BicycleEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "bicycle"), "main");
   private final ModelPart root;
   private final ModelPart rearWheel;
   private final ModelPart frontWheel;
   private final ModelPart crank;
   private final ModelPart steer;
   private final ModelPart kickstand;
   private final ModelPart mtbFork;
   private final ModelPart mtbFrame;
   private final ModelPart raceBars;
   private final ModelPart raceDisc;
   private final ModelPart delFront;
   private final ModelPart delRear;
   private final ModelPart copRear;

   public BicycleModel(ModelPart root) {
      this.root = root;
      ModelPart bike = root.getChild("bike");
      this.rearWheel = bike.getChild("rear_wheel");
      this.crank = bike.getChild("crank");
      this.steer = bike.getChild("steer");
      this.frontWheel = this.steer.getChild("fork").getChild("front_wheel");
      this.kickstand = bike.getChild("kickstand");
      this.mtbFork = this.steer.getChild("fork").getChild("mtb_fork");
      this.mtbFrame = bike.getChild("mtb_frame");
      this.raceBars = this.steer.getChild("race_bars");
      this.raceDisc = this.rearWheel.getChild("race_disc");
      this.delFront = this.steer.getChild("del_front");
      this.delRear = bike.getChild("del_rear");
      this.copRear = bike.getChild("cop_rear");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_bike = root.addOrReplaceChild(
         "bike",
         CubeListBuilder.create()
            .texOffs(40, 47)
            .addBox(-1.5F, -7.8F, -0.5F, 3.0F, 2.0F, 2.0F)
            .texOffs(110, 47)
            .addBox(-0.5F, -15.6F, 2.3F, 1.0F, 3.0F, 1.0F)
            .texOffs(40, 39)
            .addBox(-1.5F, -15.7F, -2.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(50, 47)
            .addBox(-1.0F, -15.7F, -4.5F, 2.0F, 1.0F, 3.0F)
            .texOffs(60, 47)
            .addBox(-1.0F, -15.0F, 0.3F, 2.0F, 1.0F, 3.0F)
            .texOffs(44, 18)
            .addBox(-1.0F, -12.1F, 4.0F, 2.0F, 1.0F, 9.0F)
            .texOffs(34, 53)
            .addBox(-1.0F, -11.1F, 12.7F, 2.0F, 1.0F, 2.0F)
            .texOffs(20, 39)
            .addBox(-2.0F, -13.4F, 6.7F, 4.0F, 1.0F, 6.0F)
            .texOffs(118, 39)
            .addBox(0.9F, -11.7F, 8.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(122, 39)
            .addBox(-1.9F, -11.7F, 8.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(66, 53)
            .addBox(-1.0F, -12.0F, 13.6F, 2.0F, 2.0F, 1.0F)
            .texOffs(0, 29)
            .addBox(-2.7F, -8.55F, 0.0F, 1.0F, 1.0F, 9.0F)
            .texOffs(20, 29)
            .addBox(-2.7F, -4.75F, 0.0F, 1.0F, 1.0F, 9.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_seat_tube = p_bike.addOrReplaceChild(
         "seat_tube",
         CubeListBuilder.create().texOffs(74, 29).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 7.0F),
         PartPose.offsetAndRotation(0.0F, -6.8F, 0.5F, -1.902F, 0.0F, 0.0F)
      );
      PartDefinition p_top_tube = p_bike.addOrReplaceChild(
         "top_tube",
         CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 9.0F),
         PartPose.offsetAndRotation(0.0F, -13.5F, 2.7F, -0.051F, 0.0F, 0.0F)
      );
      PartDefinition p_down_tube = p_bike.addOrReplaceChild(
         "down_tube",
         CubeListBuilder.create().texOffs(22, 18).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 9.0F),
         PartPose.offsetAndRotation(0.0F, -6.8F, 0.5F, -0.583F, 0.0F, 0.0F)
      );
      PartDefinition p_chain_stay_l = p_bike.addOrReplaceChild(
         "chain_stay_l",
         CubeListBuilder.create().texOffs(92, 29).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F),
         PartPose.offsetAndRotation(1.5F, -6.8F, 0.5F, 2.981F, 0.0F, 0.0F)
      );
      PartDefinition p_seat_stay_l = p_bike.addOrReplaceChild(
         "seat_stay_l",
         CubeListBuilder.create().texOffs(88, 18).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F),
         PartPose.offsetAndRotation(1.5F, -12.8F, 3.0F, 2.216F, 0.0F, 0.0F)
      );
      PartDefinition p_chain_stay_r = p_bike.addOrReplaceChild(
         "chain_stay_r",
         CubeListBuilder.create().texOffs(110, 29).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F),
         PartPose.offsetAndRotation(-1.5F, -6.8F, 0.5F, 2.981F, 0.0F, 0.0F)
      );
      PartDefinition p_seat_stay_r = p_bike.addOrReplaceChild(
         "seat_stay_r",
         CubeListBuilder.create().texOffs(108, 18).addBox(-0.5F, -0.5F, -9.0F, 1.0F, 1.0F, 9.0F),
         PartPose.offsetAndRotation(-1.5F, -12.8F, 3.0F, 2.216F, 0.0F, 0.0F)
      );
      PartDefinition p_head_tube = p_bike.addOrReplaceChild(
         "head_tube",
         CubeListBuilder.create().texOffs(58, 39).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, -14.728F, -6.009F, 1.307F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel = p_bike.addOrReplaceChild(
         "rear_wheel",
         CubeListBuilder.create()
            .texOffs(12, 47)
            .addBox(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F)
            .texOffs(70, 39)
            .addBox(-2.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, -5.5F, 8.5F, 0.5F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t0 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t0", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t1 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t1",
         CubeListBuilder.create().texOffs(30, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t2 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t2",
         CubeListBuilder.create().texOffs(40, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_wheel_t3 = p_rear_wheel.addOrReplaceChild(
         "rear_wheel_t3",
         CubeListBuilder.create().texOffs(50, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_race_disc = p_rear_wheel.addOrReplaceChild(
         "race_disc", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -4.5F, -4.5F, 1.0F, 9.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_crank = p_bike.addOrReplaceChild(
         "crank",
         CubeListBuilder.create()
            .texOffs(0, 39)
            .addBox(-2.7F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(0, 56)
            .addBox(-3.5F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F)
            .texOffs(4, 47)
            .addBox(2.2F, -0.4F, -0.5F, 1.0F, 4.0F, 1.0F)
            .texOffs(8, 47)
            .addBox(-3.7F, -3.6F, -0.5F, 1.0F, 4.0F, 1.0F)
            .texOffs(14, 53)
            .addBox(2.2F, 2.8F, -1.0F, 3.0F, 1.0F, 2.0F)
            .texOffs(24, 53)
            .addBox(-5.7F, -3.8F, -1.0F, 3.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -6.8F, 0.5F, 0.225F, 0.0F, 0.0F)
      );
      PartDefinition p_crank_45 = p_crank.addOrReplaceChild(
         "crank_45",
         CubeListBuilder.create().texOffs(10, 39).addBox(-2.7F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_kickstand = p_bike.addOrReplaceChild(
         "kickstand",
         CubeListBuilder.create()
            .texOffs(0, 47)
            .addBox(-0.5F, -0.1F, -0.5F, 1.0F, 5.0F, 1.0F)
            .texOffs(72, 53)
            .addBox(-0.5F, 4.7F, -1.4F, 1.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(1.7F, -5.4F, 3.6F, 0.0F, 0.0F, -0.244F)
      );
      PartDefinition p_steer = p_bike.addOrReplaceChild(
         "steer",
         CubeListBuilder.create()
            .texOffs(114, 47)
            .addBox(-0.5F, -2.9F, -0.2F, 1.0F, 3.0F, 1.0F)
            .texOffs(92, 53)
            .addBox(-5.0F, -3.3F, 0.5F, 10.0F, 1.0F, 1.0F)
            .texOffs(84, 53)
            .addBox(2.9F, -3.1F, 0.5F, 1.0F, 2.0F, 1.0F)
            .texOffs(88, 53)
            .addBox(-3.9F, -3.1F, 0.5F, 1.0F, 2.0F, 1.0F)
            .texOffs(16, 56)
            .addBox(4.6F, -3.3F, 0.5F, 2.0F, 1.0F, 1.0F)
            .texOffs(70, 47)
            .addBox(3.7F, -2.6F, -2.2F, 1.0F, 1.0F, 3.0F)
            .texOffs(22, 56)
            .addBox(-6.6F, -3.3F, 0.5F, 2.0F, 1.0F, 1.0F)
            .texOffs(78, 47)
            .addBox(-4.7F, -2.6F, -2.2F, 1.0F, 1.0F, 3.0F)
            .texOffs(42, 53)
            .addBox(0.6F, -4.0F, 0.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(50, 53)
            .addBox(0.6F, -4.9F, 0.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(78, 53)
            .addBox(-0.5F, -1.5F, -2.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(86, 47)
            .addBox(-1.0F, -2.2F, -3.6F, 2.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, -15.5F, -5.8F)
      );
      PartDefinition p_fork = p_steer.addOrReplaceChild(
         "fork",
         CubeListBuilder.create()
            .texOffs(0, 53)
            .addBox(-2.5F, 0.3F, -1.0F, 5.0F, 1.0F, 2.0F)
            .texOffs(40, 29)
            .addBox(1.4F, 1.079F, -0.5F, 1.0F, 9.0F, 1.0F)
            .texOffs(44, 29)
            .addBox(-2.4F, 1.079F, -0.5F, 1.0F, 9.0F, 1.0F)
            .texOffs(66, 18)
            .addBox(-1.0F, 3.358F, -4.8F, 2.0F, 1.0F, 9.0F)
            .texOffs(58, 53)
            .addBox(-1.0F, 4.458F, -5.8F, 2.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.264F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel = p_fork.addOrReplaceChild(
         "front_wheel",
         CubeListBuilder.create().texOffs(26, 47).addBox(-2.5F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 10.358F, 0.0F, 0.5F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t0 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t0", CubeListBuilder.create().texOffs(60, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t1 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t1",
         CubeListBuilder.create().texOffs(70, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t2 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t2",
         CubeListBuilder.create().texOffs(80, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_front_wheel_t3 = p_front_wheel.addOrReplaceChild(
         "front_wheel_t3",
         CubeListBuilder.create().texOffs(90, 0).addBox(-0.5F, -5.5F, -2.0F, 1.0F, 11.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_mtb_fork = p_fork.addOrReplaceChild(
         "mtb_fork",
         CubeListBuilder.create()
            .texOffs(78, 39)
            .addBox(0.9F, 2.179F, -1.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(86, 39)
            .addBox(-2.9F, 2.179F, -1.0F, 2.0F, 4.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_race_bars = p_steer.addOrReplaceChild(
         "race_bars",
         CubeListBuilder.create()
            .texOffs(102, 39)
            .addBox(4.1F, -3.1F, -1.9F, 1.0F, 3.0F, 3.0F)
            .texOffs(110, 39)
            .addBox(-5.1F, -3.1F, -1.9F, 1.0F, 3.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_del_front = p_steer.addOrReplaceChild(
         "del_front", CubeListBuilder.create().texOffs(48, 29).addBox(-4.0F, -0.8F, -7.5F, 8.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_mtb_frame = p_bike.addOrReplaceChild(
         "mtb_frame", CubeListBuilder.create().texOffs(94, 39).addBox(0.8F, -12.0F, -2.6F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_del_rear = p_bike.addOrReplaceChild(
         "del_rear", CubeListBuilder.create().texOffs(100, 0).addBox(-3.0F, -19.4F, 6.2F, 6.0F, 6.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_cop_rear = p_bike.addOrReplaceChild(
         "cop_rear",
         CubeListBuilder.create()
            .texOffs(94, 47)
            .addBox(0.2F, -14.8F, 8.7F, 2.0F, 2.0F, 2.0F)
            .texOffs(102, 47)
            .addBox(-2.2F, -14.8F, 8.7F, 2.0F, 2.0F, 2.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 128, 128);
   }

   public void pose(float wheelRot, float steerRot, boolean parked) {
      this.frontWheel.xRot = wheelRot;
      this.rearWheel.xRot = wheelRot;
      this.crank.xRot = wheelRot * 0.45F;
      this.steer.yRot = steerRot;
      this.kickstand.visible = parked;
   }

   public void setSkin(int skin) {
      this.mtbFork.visible = skin == 1;
      this.mtbFrame.visible = skin == 1;
      this.raceBars.visible = skin == 2;
      this.raceDisc.visible = skin == 2;
      this.delFront.visible = skin == 3;
      this.delRear.visible = skin == 3;
      this.copRear.visible = skin == 4;
   }

   public void setupAnim(BicycleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
