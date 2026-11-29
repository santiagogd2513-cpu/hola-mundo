package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HelicopterEntity;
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

public class HelicopterModel extends EntityModel<HelicopterEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "helicopter"), "main");
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final ModelPart rotor;
   private final ModelPart tailRotor;
   private final ModelPart police;
   private final ModelPart fire;
   private final ModelPart news;
   private final ModelPart bar;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart sirenBtn;
   private boolean barsOn;

   public HelicopterModel(ModelPart root) {
      this.root = root;
      this.body = root.getChild("body");
      this.glass = root.getChild("glass");
      this.rotor = this.body.getChild("rotor");
      this.tailRotor = this.body.getChild("tail_rotor");
      this.police = this.body.getChild("police");
      this.fire = this.body.getChild("fire");
      this.news = this.body.getChild("news");
      this.bar = this.body.getChild("bar");
      this.barRed = this.body.getChild("bar_red");
      this.barBlue = this.body.getChild("bar_blue");
      this.sirenBtn = this.body.getChild("siren_btn");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(92, 144)
            .addBox(10.0F, -2.0F, 0.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(144, 144)
            .addBox(-12.0F, -2.0F, 0.0F, 2.0F, 2.0F, 24.0F)
            .texOffs(72, 174)
            .addBox(10.0F, -2.0F, -22.0F, 2.0F, 2.0F, 22.0F)
            .texOffs(120, 174)
            .addBox(-12.0F, -2.0F, -22.0F, 2.0F, 2.0F, 22.0F)
            .texOffs(126, 273)
            .addBox(10.0F, -6.0F, -24.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(134, 273)
            .addBox(-12.0F, -6.0F, -24.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(100, 279)
            .addBox(10.0F, -4.0F, 24.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(108, 279)
            .addBox(-12.0F, -4.0F, 24.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(244, 246)
            .addBox(9.0F, -7.0F, -10.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(0, 254)
            .addBox(-11.0F, -7.0F, -10.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(8, 254)
            .addBox(9.0F, -7.0F, 14.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(16, 254)
            .addBox(-11.0F, -7.0F, 14.0F, 2.0F, 5.0F, 2.0F)
            .texOffs(0, 279)
            .addBox(-10.0F, -6.0F, -10.0F, 20.0F, 2.0F, 2.0F)
            .texOffs(44, 279)
            .addBox(-10.0F, -6.0F, 14.0F, 20.0F, 2.0F, 2.0F)
            .texOffs(0, 104)
            .addBox(-10.0F, -8.0F, -14.0F, 20.0F, 2.0F, 38.0F)
            .texOffs(100, 0)
            .addBox(10.0F, -20.0F, -14.0F, 2.0F, 12.0F, 38.0F)
            .texOffs(0, 54)
            .addBox(-12.0F, -20.0F, -14.0F, 2.0F, 12.0F, 38.0F)
            .texOffs(200, 198)
            .addBox(10.0F, -34.0F, -14.0F, 2.0F, 14.0F, 3.0F)
            .texOffs(210, 198)
            .addBox(-12.0F, -34.0F, -14.0F, 2.0F, 14.0F, 3.0F)
            .texOffs(220, 198)
            .addBox(10.0F, -34.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .texOffs(228, 198)
            .addBox(-12.0F, -34.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .texOffs(176, 198)
            .addBox(10.0F, -34.0F, 22.0F, 2.0F, 14.0F, 4.0F)
            .texOffs(188, 198)
            .addBox(-12.0F, -34.0F, 22.0F, 2.0F, 14.0F, 4.0F)
            .texOffs(48, 144)
            .addBox(-10.0F, -34.0F, 24.0F, 20.0F, 26.0F, 2.0F)
            .texOffs(80, 54)
            .addBox(-12.0F, -36.0F, -14.0F, 24.0F, 2.0F, 40.0F)
            .texOffs(0, 246)
            .addBox(-12.0F, -34.0F, -14.0F, 24.0F, 4.0F, 4.0F)
            .texOffs(0, 219)
            .addBox(-10.0F, -13.0F, -24.0F, 20.0F, 5.0F, 10.0F)
            .texOffs(56, 246)
            .addBox(-7.0F, -12.0F, -28.0F, 14.0F, 4.0F, 4.0F)
            .texOffs(158, 234)
            .addBox(-10.0F, -19.0F, -12.0F, 20.0F, 6.0F, 4.0F)
            .texOffs(144, 219)
            .addBox(-8.0F, -8.0F, -22.0F, 16.0F, 3.0F, 10.0F)
            .texOffs(164, 279)
            .addBox(3.0F, -11.0F, -29.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(172, 279)
            .addBox(-6.0F, -11.0F, -29.0F, 3.0F, 2.0F, 1.0F)
            .texOffs(186, 273)
            .addBox(-2.0F, -5.0F, -19.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(180, 279)
            .addBox(-1.0F, -37.0F, 22.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(0, 234)
            .addBox(2.0F, -12.0F, -4.0F, 8.0F, 4.0F, 8.0F)
            .texOffs(104, 219)
            .addBox(2.0F, -24.0F, 4.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(80, 273)
            .addBox(4.0F, -28.0F, 4.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(32, 234)
            .addBox(-10.0F, -12.0F, -4.0F, 8.0F, 4.0F, 8.0F)
            .texOffs(124, 219)
            .addBox(-10.0F, -24.0F, 4.0F, 8.0F, 12.0F, 2.0F)
            .texOffs(92, 273)
            .addBox(-8.0F, -28.0F, 4.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(196, 219)
            .addBox(-10.0F, -12.0F, 10.0F, 20.0F, 4.0F, 8.0F)
            .texOffs(60, 219)
            .addBox(-10.0F, -24.0F, 18.0F, 20.0F, 12.0F, 2.0F)
            .texOffs(76, 198)
            .addBox(-2.0F, -14.0F, -10.0F, 4.0F, 6.0F, 14.0F)
            .texOffs(188, 279)
            .addBox(-8.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(194, 279)
            .addBox(-5.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(200, 279)
            .addBox(5.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(206, 279)
            .addBox(8.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(212, 279)
            .addBox(-1.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(168, 246)
            .addBox(5.0F, -15.0F, -6.0F, 2.0F, 7.0F, 1.0F)
            .texOffs(218, 279)
            .addBox(5.0F, -17.0F, -6.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(174, 246)
            .addBox(-7.0F, -15.0F, -6.0F, 2.0F, 7.0F, 1.0F)
            .texOffs(224, 279)
            .addBox(-7.0F, -17.0F, -6.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(92, 246)
            .addBox(-5.0F, -34.0F, -8.0F, 10.0F, 2.0F, 6.0F)
            .texOffs(230, 279)
            .addBox(-3.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(236, 279)
            .addBox(-1.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(242, 279)
            .addBox(1.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(248, 279)
            .addBox(3.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .texOffs(0, 174)
            .addBox(-8.0F, -40.0F, -2.0F, 16.0F, 4.0F, 20.0F)
            .texOffs(48, 273)
            .addBox(-2.0F, -42.0F, 12.0F, 4.0F, 2.0F, 4.0F)
            .texOffs(226, 234)
            .addBox(-2.0F, -46.0F, 0.0F, 4.0F, 6.0F, 4.0F)
            .texOffs(20, 198)
            .addBox(-9.0F, -18.0F, 26.0F, 18.0F, 10.0F, 10.0F)
            .texOffs(0, 0)
            .addBox(-4.0F, -30.0F, 26.0F, 8.0F, 12.0F, 42.0F)
            .texOffs(144, 198)
            .addBox(-3.0F, -29.0F, 68.0F, 6.0F, 9.0F, 10.0F)
            .texOffs(196, 144)
            .addBox(-1.0F, -46.0F, 72.0F, 2.0F, 17.0F, 8.0F)
            .texOffs(156, 246)
            .addBox(-1.0F, -20.0F, 74.0F, 2.0F, 4.0F, 4.0F)
            .texOffs(180, 246)
            .addBox(1.0F, -25.0F, 70.0F, 10.0F, 1.0F, 6.0F)
            .texOffs(212, 246)
            .addBox(-11.0F, -25.0F, 70.0F, 10.0F, 1.0F, 6.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_rotor = p_body.addOrReplaceChild(
         "rotor",
         CubeListBuilder.create()
            .texOffs(98, 234)
            .addBox(-4.0F, -2.5F, -4.0F, 8.0F, 3.0F, 8.0F)
            .texOffs(0, 261)
            .addBox(-56.0F, -1.0F, -2.5F, 112.0F, 1.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, -46.0F, 2.0F, 0.0F, 0.5F, 0.0F)
      );
      PartDefinition p_blade_b_part = p_rotor.addOrReplaceChild(
         "blade_b_part",
         CubeListBuilder.create().texOffs(0, 267).addBox(-56.0F, -0.5F, -2.5F, 112.0F, 1.0F, 5.0F),
         PartPose.offsetAndRotation(0.0F, -1.5F, 0.0F, 0.0F, 1.571F, 0.0F)
      );
      PartDefinition p_tail_rotor = p_body.addOrReplaceChild(
         "tail_rotor",
         CubeListBuilder.create()
            .texOffs(116, 273)
            .addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F)
            .texOffs(236, 198)
            .addBox(0.5F, -7.0F, -1.0F, 1.0F, 14.0F, 2.0F),
         PartPose.offsetAndRotation(3.0F, -38.0F, 76.0F, 0.3F, 0.0F, 0.0F)
      );
      PartDefinition p_tr_blade_b_part = p_tail_rotor.addOrReplaceChild(
         "tr_blade_b_part",
         CubeListBuilder.create().texOffs(242, 198).addBox(-0.5F, -7.0F, -1.0F, 1.0F, 14.0F, 2.0F),
         PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(212, 174)
            .addBox(10.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .texOffs(220, 174)
            .addBox(-12.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .texOffs(228, 174)
            .addBox(-1.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .texOffs(116, 279)
            .addBox(-11.0F, -1.0F, -1.0F, 22.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -12.0F, -23.0F, -0.541F, 0.0F, 0.0F)
      );
      PartDefinition p_siren_btn = p_body.addOrReplaceChild(
         "siren_btn", CubeListBuilder.create().texOffs(0, 283).addBox(2.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar = p_body.addOrReplaceChild(
         "bar",
         CubeListBuilder.create()
            .texOffs(142, 273)
            .addBox(-9.0F, -37.0F, -8.0F, 18.0F, 1.0F, 4.0F)
            .texOffs(104, 273)
            .addBox(-1.0F, -39.0F, -8.0F, 2.0F, 2.0F, 4.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_body.addOrReplaceChild(
         "bar_red", CubeListBuilder.create().texOffs(0, 273).addBox(1.0F, -39.0F, -8.0F, 8.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_body.addOrReplaceChild(
         "bar_blue", CubeListBuilder.create().texOffs(24, 273).addBox(-9.0F, -39.0F, -8.0F, 8.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.addOrReplaceChild(
         "police",
         CubeListBuilder.create()
            .texOffs(88, 279)
            .addBox(10.0F, -17.0F, -18.0F, 4.0F, 2.0F, 2.0F)
            .texOffs(112, 198)
            .addBox(14.0F, -21.0F, -22.0F, 6.0F, 10.0F, 10.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_fire = p_body.addOrReplaceChild(
         "fire",
         CubeListBuilder.create()
            .texOffs(204, 104)
            .addBox(12.0F, -18.0F, 0.0F, 4.0F, 10.0F, 20.0F)
            .texOffs(0, 144)
            .addBox(-16.0F, -18.0F, 0.0F, 4.0F, 10.0F, 20.0F)
            .texOffs(64, 273)
            .addBox(-2.0F, -7.0F, -26.0F, 4.0F, 2.0F, 4.0F)
            .texOffs(206, 234)
            .addBox(-1.0F, -7.0F, -34.0F, 2.0F, 2.0F, 8.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_news = p_body.addOrReplaceChild(
         "news",
         CubeListBuilder.create()
            .texOffs(202, 273)
            .addBox(-2.0F, -8.0F, -27.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(130, 234)
            .addBox(-3.0F, -7.0F, -28.0F, 6.0F, 5.0F, 6.0F)
            .texOffs(218, 273)
            .addBox(-1.0F, -39.0F, 22.0F, 2.0F, 3.0F, 2.0F)
            .texOffs(124, 246)
            .addBox(-5.0F, -41.0F, 20.0F, 10.0F, 2.0F, 6.0F)
            .texOffs(154, 234)
            .addBox(6.0F, -46.0F, 23.0F, 1.0F, 10.0F, 1.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(168, 174)
            .addBox(11.0F, -33.0F, -11.0F, 1.0F, 13.0F, 10.0F)
            .texOffs(190, 174)
            .addBox(-12.0F, -33.0F, -11.0F, 1.0F, 13.0F, 10.0F)
            .texOffs(116, 104)
            .addBox(11.0F, -33.0F, 1.0F, 1.0F, 13.0F, 21.0F)
            .texOffs(160, 104)
            .addBox(-12.0F, -33.0F, 1.0F, 1.0F, 13.0F, 21.0F)
            .texOffs(64, 234)
            .addBox(-8.0F, -32.0F, 25.0F, 16.0F, 10.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create()
            .texOffs(236, 174)
            .addBox(1.0F, -20.5F, -0.5F, 9.0F, 20.0F, 1.0F)
            .texOffs(0, 198)
            .addBox(-10.0F, -20.5F, -0.5F, 9.0F, 20.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -12.0F, -23.0F, -0.541F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 256, 448);
   }

   public void pose(float rotorAngle, float tailAngle) {
      this.rotor.yRot = rotorAngle;
      this.tailRotor.xRot = tailAngle;
   }

   public void setSkin(int skin) {
      this.police.visible = skin == 1;
      this.fire.visible = skin == 2;
      this.news.visible = skin == 3;
      this.barsOn = skin == 1 || skin == 2;
      this.bar.visible = this.barsOn;
      this.sirenBtn.visible = this.barsOn;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.visible = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.visible = this.barsOn && (phase == -2 || phase == 1);
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(HelicopterEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
