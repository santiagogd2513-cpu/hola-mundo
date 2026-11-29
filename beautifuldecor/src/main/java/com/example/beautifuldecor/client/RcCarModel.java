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
      ModelPart body = root.getChild("body");
      this.steerL = body.getChild("steer_l");
      this.steerR = body.getChild("steer_r");
      this.wheelFl = this.steerL.getChild("wheel_fl");
      this.wheelFr = this.steerR.getChild("wheel_fr");
      this.wheelRl = body.getChild("wheel_rl");
      this.wheelRr = body.getChild("wheel_rr");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-6.0F, -2.0F, -14.0F, 12.0F, 1.0F, 28.0F)
            .texOffs(0, 76)
            .addBox(-6.0F, -1.0F, -16.0F, 12.0F, 1.0F, 3.0F)
            .texOffs(50, 69)
            .addBox(-5.0F, -1.0F, 12.0F, 10.0F, 1.0F, 4.0F)
            .texOffs(72, 76)
            .addBox(1.0F, -4.0F, 16.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(78, 76)
            .addBox(-3.0F, -4.0F, 16.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(58, 46)
            .addBox(-6.0F, -5.0F, 12.0F, 12.0F, 3.0F, 4.0F)
            .texOffs(50, 29)
            .addBox(-4.5F, -6.0F, 6.0F, 9.0F, 4.0F, 6.0F)
            .texOffs(0, 29)
            .addBox(-6.0F, -6.0F, -7.0F, 12.0F, 4.0F, 13.0F)
            .texOffs(80, 29)
            .addBox(-4.5F, -5.0F, -13.0F, 9.0F, 3.0F, 6.0F)
            .texOffs(20, 69)
            .addBox(-6.0F, -4.0F, -16.0F, 12.0F, 3.0F, 3.0F)
            .texOffs(28, 55)
            .addBox(4.5F, -6.0F, 6.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(46, 55)
            .addBox(4.5F, -6.0F, -13.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(64, 55)
            .addBox(-7.5F, -6.0F, 6.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(82, 55)
            .addBox(-7.5F, -6.0F, -13.0F, 3.0F, 1.0F, 6.0F)
            .texOffs(0, 46)
            .addBox(-4.0F, -8.0F, -1.0F, 8.0F, 2.0F, 7.0F)
            .texOffs(30, 46)
            .addBox(-3.5F, -9.0F, -1.0F, 7.0F, 1.0F, 7.0F)
            .texOffs(84, 76)
            .addBox(4.0F, -8.0F, -3.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(90, 76)
            .addBox(-6.0F, -8.0F, -3.0F, 2.0F, 1.0F, 1.0F)
            .texOffs(30, 76)
            .addBox(-4.0F, -7.0F, -4.0F, 8.0F, 1.0F, 3.0F)
            .texOffs(78, 69)
            .addBox(-4.0F, -7.0F, 6.0F, 8.0F, 1.0F, 4.0F)
            .texOffs(52, 76)
            .addBox(-4.0F, -8.0F, 6.0F, 8.0F, 1.0F, 2.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.addOrReplaceChild("wheel_rl", CubeListBuilder.create(), PartPose.offset(6.0F, -2.5F, 9.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t0", CubeListBuilder.create().texOffs(100, 55).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t1",
         CubeListBuilder.create().texOffs(110, 55).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t2",
         CubeListBuilder.create().texOffs(0, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.addOrReplaceChild(
         "wheel_rl_t3",
         CubeListBuilder.create().texOffs(10, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.addOrReplaceChild("steer_l", CubeListBuilder.create(), PartPose.offset(6.0F, -2.5F, -10.0F));
      PartDefinition p_wheel_fl = p_steer_l.addOrReplaceChild("wheel_fl", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t0", CubeListBuilder.create().texOffs(20, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t1",
         CubeListBuilder.create().texOffs(30, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t2",
         CubeListBuilder.create().texOffs(40, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.addOrReplaceChild(
         "wheel_fl_t3",
         CubeListBuilder.create().texOffs(50, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.addOrReplaceChild("wheel_rr", CubeListBuilder.create(), PartPose.offset(-6.0F, -2.5F, 9.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t0", CubeListBuilder.create().texOffs(60, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t1",
         CubeListBuilder.create().texOffs(70, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t2",
         CubeListBuilder.create().texOffs(80, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.addOrReplaceChild(
         "wheel_rr_t3",
         CubeListBuilder.create().texOffs(90, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.addOrReplaceChild("steer_r", CubeListBuilder.create(), PartPose.offset(-6.0F, -2.5F, -10.0F));
      PartDefinition p_wheel_fr = p_steer_r.addOrReplaceChild("wheel_fr", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t0", CubeListBuilder.create().texOffs(100, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t1",
         CubeListBuilder.create().texOffs(110, 62).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t2",
         CubeListBuilder.create().texOffs(0, 69).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.addOrReplaceChild(
         "wheel_fr_t3",
         CubeListBuilder.create().texOffs(10, 69).addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_windshield = p_body.addOrReplaceChild(
         "windshield",
         CubeListBuilder.create().texOffs(90, 46).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, -7.2F, -3.0F, 0.393F, 0.0F, 0.0F)
      );
      PartDefinition p_engine_cover = p_body.addOrReplaceChild(
         "engine_cover",
         CubeListBuilder.create().texOffs(0, 55).addBox(-4.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, -7.2F, 9.0F, -0.393F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 128, 128);
   }

   public void pose(float wheelRot, float steerRot) {
      this.wheelFl.xRot = wheelRot;
      this.wheelFr.xRot = wheelRot;
      this.wheelRl.xRot = wheelRot;
      this.wheelRr.xRot = wheelRot;
      this.steerL.yRot = steerRot;
      this.steerR.yRot = steerRot;
   }

   public void setupAnim(RcCarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
