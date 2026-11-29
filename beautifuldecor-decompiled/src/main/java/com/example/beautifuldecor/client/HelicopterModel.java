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
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.rotor = this.body.m_171324_("rotor");
      this.tailRotor = this.body.m_171324_("tail_rotor");
      this.police = this.body.m_171324_("police");
      this.fire = this.body.m_171324_("fire");
      this.news = this.body.m_171324_("news");
      this.bar = this.body.m_171324_("bar");
      this.barRed = this.body.m_171324_("bar_red");
      this.barBlue = this.body.m_171324_("bar_blue");
      this.sirenBtn = this.body.m_171324_("siren_btn");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(92, 144)
            .m_171481_(10.0F, -2.0F, 0.0F, 2.0F, 2.0F, 24.0F)
            .m_171514_(144, 144)
            .m_171481_(-12.0F, -2.0F, 0.0F, 2.0F, 2.0F, 24.0F)
            .m_171514_(72, 174)
            .m_171481_(10.0F, -2.0F, -22.0F, 2.0F, 2.0F, 22.0F)
            .m_171514_(120, 174)
            .m_171481_(-12.0F, -2.0F, -22.0F, 2.0F, 2.0F, 22.0F)
            .m_171514_(126, 273)
            .m_171481_(10.0F, -6.0F, -24.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(134, 273)
            .m_171481_(-12.0F, -6.0F, -24.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(100, 279)
            .m_171481_(10.0F, -4.0F, 24.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(108, 279)
            .m_171481_(-12.0F, -4.0F, 24.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(244, 246)
            .m_171481_(9.0F, -7.0F, -10.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(0, 254)
            .m_171481_(-11.0F, -7.0F, -10.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(8, 254)
            .m_171481_(9.0F, -7.0F, 14.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(16, 254)
            .m_171481_(-11.0F, -7.0F, 14.0F, 2.0F, 5.0F, 2.0F)
            .m_171514_(0, 279)
            .m_171481_(-10.0F, -6.0F, -10.0F, 20.0F, 2.0F, 2.0F)
            .m_171514_(44, 279)
            .m_171481_(-10.0F, -6.0F, 14.0F, 20.0F, 2.0F, 2.0F)
            .m_171514_(0, 104)
            .m_171481_(-10.0F, -8.0F, -14.0F, 20.0F, 2.0F, 38.0F)
            .m_171514_(100, 0)
            .m_171481_(10.0F, -20.0F, -14.0F, 2.0F, 12.0F, 38.0F)
            .m_171514_(0, 54)
            .m_171481_(-12.0F, -20.0F, -14.0F, 2.0F, 12.0F, 38.0F)
            .m_171514_(200, 198)
            .m_171481_(10.0F, -34.0F, -14.0F, 2.0F, 14.0F, 3.0F)
            .m_171514_(210, 198)
            .m_171481_(-12.0F, -34.0F, -14.0F, 2.0F, 14.0F, 3.0F)
            .m_171514_(220, 198)
            .m_171481_(10.0F, -34.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .m_171514_(228, 198)
            .m_171481_(-12.0F, -34.0F, -1.0F, 2.0F, 14.0F, 2.0F)
            .m_171514_(176, 198)
            .m_171481_(10.0F, -34.0F, 22.0F, 2.0F, 14.0F, 4.0F)
            .m_171514_(188, 198)
            .m_171481_(-12.0F, -34.0F, 22.0F, 2.0F, 14.0F, 4.0F)
            .m_171514_(48, 144)
            .m_171481_(-10.0F, -34.0F, 24.0F, 20.0F, 26.0F, 2.0F)
            .m_171514_(80, 54)
            .m_171481_(-12.0F, -36.0F, -14.0F, 24.0F, 2.0F, 40.0F)
            .m_171514_(0, 246)
            .m_171481_(-12.0F, -34.0F, -14.0F, 24.0F, 4.0F, 4.0F)
            .m_171514_(0, 219)
            .m_171481_(-10.0F, -13.0F, -24.0F, 20.0F, 5.0F, 10.0F)
            .m_171514_(56, 246)
            .m_171481_(-7.0F, -12.0F, -28.0F, 14.0F, 4.0F, 4.0F)
            .m_171514_(158, 234)
            .m_171481_(-10.0F, -19.0F, -12.0F, 20.0F, 6.0F, 4.0F)
            .m_171514_(144, 219)
            .m_171481_(-8.0F, -8.0F, -22.0F, 16.0F, 3.0F, 10.0F)
            .m_171514_(164, 279)
            .m_171481_(3.0F, -11.0F, -29.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(172, 279)
            .m_171481_(-6.0F, -11.0F, -29.0F, 3.0F, 2.0F, 1.0F)
            .m_171514_(186, 273)
            .m_171481_(-2.0F, -5.0F, -19.0F, 4.0F, 1.0F, 4.0F)
            .m_171514_(180, 279)
            .m_171481_(-1.0F, -37.0F, 22.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(0, 234)
            .m_171481_(2.0F, -12.0F, -4.0F, 8.0F, 4.0F, 8.0F)
            .m_171514_(104, 219)
            .m_171481_(2.0F, -24.0F, 4.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(80, 273)
            .m_171481_(4.0F, -28.0F, 4.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(32, 234)
            .m_171481_(-10.0F, -12.0F, -4.0F, 8.0F, 4.0F, 8.0F)
            .m_171514_(124, 219)
            .m_171481_(-10.0F, -24.0F, 4.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(92, 273)
            .m_171481_(-8.0F, -28.0F, 4.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(196, 219)
            .m_171481_(-10.0F, -12.0F, 10.0F, 20.0F, 4.0F, 8.0F)
            .m_171514_(60, 219)
            .m_171481_(-10.0F, -24.0F, 18.0F, 20.0F, 12.0F, 2.0F)
            .m_171514_(76, 198)
            .m_171481_(-2.0F, -14.0F, -10.0F, 4.0F, 6.0F, 14.0F)
            .m_171514_(188, 279)
            .m_171481_(-8.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(194, 279)
            .m_171481_(-5.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(200, 279)
            .m_171481_(5.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(206, 279)
            .m_171481_(8.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(212, 279)
            .m_171481_(-1.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(168, 246)
            .m_171481_(5.0F, -15.0F, -6.0F, 2.0F, 7.0F, 1.0F)
            .m_171514_(218, 279)
            .m_171481_(5.0F, -17.0F, -6.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(174, 246)
            .m_171481_(-7.0F, -15.0F, -6.0F, 2.0F, 7.0F, 1.0F)
            .m_171514_(224, 279)
            .m_171481_(-7.0F, -17.0F, -6.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(92, 246)
            .m_171481_(-5.0F, -34.0F, -8.0F, 10.0F, 2.0F, 6.0F)
            .m_171514_(230, 279)
            .m_171481_(-3.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(236, 279)
            .m_171481_(-1.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(242, 279)
            .m_171481_(1.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(248, 279)
            .m_171481_(3.0F, -32.0F, -6.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(0, 174)
            .m_171481_(-8.0F, -40.0F, -2.0F, 16.0F, 4.0F, 20.0F)
            .m_171514_(48, 273)
            .m_171481_(-2.0F, -42.0F, 12.0F, 4.0F, 2.0F, 4.0F)
            .m_171514_(226, 234)
            .m_171481_(-2.0F, -46.0F, 0.0F, 4.0F, 6.0F, 4.0F)
            .m_171514_(20, 198)
            .m_171481_(-9.0F, -18.0F, 26.0F, 18.0F, 10.0F, 10.0F)
            .m_171514_(0, 0)
            .m_171481_(-4.0F, -30.0F, 26.0F, 8.0F, 12.0F, 42.0F)
            .m_171514_(144, 198)
            .m_171481_(-3.0F, -29.0F, 68.0F, 6.0F, 9.0F, 10.0F)
            .m_171514_(196, 144)
            .m_171481_(-1.0F, -46.0F, 72.0F, 2.0F, 17.0F, 8.0F)
            .m_171514_(156, 246)
            .m_171481_(-1.0F, -20.0F, 74.0F, 2.0F, 4.0F, 4.0F)
            .m_171514_(180, 246)
            .m_171481_(1.0F, -25.0F, 70.0F, 10.0F, 1.0F, 6.0F)
            .m_171514_(212, 246)
            .m_171481_(-11.0F, -25.0F, 70.0F, 10.0F, 1.0F, 6.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_rotor = p_body.m_171599_(
         "rotor",
         CubeListBuilder.m_171558_()
            .m_171514_(98, 234)
            .m_171481_(-4.0F, -2.5F, -4.0F, 8.0F, 3.0F, 8.0F)
            .m_171514_(0, 261)
            .m_171481_(-56.0F, -1.0F, -2.5F, 112.0F, 1.0F, 5.0F),
         PartPose.m_171423_(0.0F, -46.0F, 2.0F, 0.0F, 0.5F, 0.0F)
      );
      PartDefinition p_blade_b_part = p_rotor.m_171599_(
         "blade_b_part",
         CubeListBuilder.m_171558_().m_171514_(0, 267).m_171481_(-56.0F, -0.5F, -2.5F, 112.0F, 1.0F, 5.0F),
         PartPose.m_171423_(0.0F, -1.5F, 0.0F, 0.0F, 1.571F, 0.0F)
      );
      PartDefinition p_tail_rotor = p_body.m_171599_(
         "tail_rotor",
         CubeListBuilder.m_171558_()
            .m_171514_(116, 273)
            .m_171481_(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F)
            .m_171514_(236, 198)
            .m_171481_(0.5F, -7.0F, -1.0F, 1.0F, 14.0F, 2.0F),
         PartPose.m_171423_(3.0F, -38.0F, 76.0F, 0.3F, 0.0F, 0.0F)
      );
      PartDefinition p_tr_blade_b_part = p_tail_rotor.m_171599_(
         "tr_blade_b_part",
         CubeListBuilder.m_171558_().m_171514_(242, 198).m_171481_(-0.5F, -7.0F, -1.0F, 1.0F, 14.0F, 2.0F),
         PartPose.m_171423_(1.5F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.m_171599_(
         "ws_frame",
         CubeListBuilder.m_171558_()
            .m_171514_(212, 174)
            .m_171481_(10.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .m_171514_(220, 174)
            .m_171481_(-12.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .m_171514_(228, 174)
            .m_171481_(-1.0F, -21.0F, -1.0F, 2.0F, 21.0F, 2.0F)
            .m_171514_(116, 279)
            .m_171481_(-11.0F, -1.0F, -1.0F, 22.0F, 1.0F, 2.0F),
         PartPose.m_171423_(0.0F, -12.0F, -23.0F, -0.541F, 0.0F, 0.0F)
      );
      PartDefinition p_siren_btn = p_body.m_171599_(
         "siren_btn", CubeListBuilder.m_171558_().m_171514_(0, 283).m_171481_(2.0F, -17.0F, -8.0F, 2.0F, 2.0F, 1.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar = p_body.m_171599_(
         "bar",
         CubeListBuilder.m_171558_()
            .m_171514_(142, 273)
            .m_171481_(-9.0F, -37.0F, -8.0F, 18.0F, 1.0F, 4.0F)
            .m_171514_(104, 273)
            .m_171481_(-1.0F, -39.0F, -8.0F, 2.0F, 2.0F, 4.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_red = p_body.m_171599_(
         "bar_red", CubeListBuilder.m_171558_().m_171514_(0, 273).m_171481_(1.0F, -39.0F, -8.0F, 8.0F, 2.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bar_blue = p_body.m_171599_(
         "bar_blue", CubeListBuilder.m_171558_().m_171514_(24, 273).m_171481_(-9.0F, -39.0F, -8.0F, 8.0F, 2.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.m_171599_(
         "police",
         CubeListBuilder.m_171558_()
            .m_171514_(88, 279)
            .m_171481_(10.0F, -17.0F, -18.0F, 4.0F, 2.0F, 2.0F)
            .m_171514_(112, 198)
            .m_171481_(14.0F, -21.0F, -22.0F, 6.0F, 10.0F, 10.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_fire = p_body.m_171599_(
         "fire",
         CubeListBuilder.m_171558_()
            .m_171514_(204, 104)
            .m_171481_(12.0F, -18.0F, 0.0F, 4.0F, 10.0F, 20.0F)
            .m_171514_(0, 144)
            .m_171481_(-16.0F, -18.0F, 0.0F, 4.0F, 10.0F, 20.0F)
            .m_171514_(64, 273)
            .m_171481_(-2.0F, -7.0F, -26.0F, 4.0F, 2.0F, 4.0F)
            .m_171514_(206, 234)
            .m_171481_(-1.0F, -7.0F, -34.0F, 2.0F, 2.0F, 8.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_news = p_body.m_171599_(
         "news",
         CubeListBuilder.m_171558_()
            .m_171514_(202, 273)
            .m_171481_(-2.0F, -8.0F, -27.0F, 4.0F, 1.0F, 4.0F)
            .m_171514_(130, 234)
            .m_171481_(-3.0F, -7.0F, -28.0F, 6.0F, 5.0F, 6.0F)
            .m_171514_(218, 273)
            .m_171481_(-1.0F, -39.0F, 22.0F, 2.0F, 3.0F, 2.0F)
            .m_171514_(124, 246)
            .m_171481_(-5.0F, -41.0F, 20.0F, 10.0F, 2.0F, 6.0F)
            .m_171514_(154, 234)
            .m_171481_(6.0F, -46.0F, 23.0F, 1.0F, 10.0F, 1.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(168, 174)
            .m_171481_(11.0F, -33.0F, -11.0F, 1.0F, 13.0F, 10.0F)
            .m_171514_(190, 174)
            .m_171481_(-12.0F, -33.0F, -11.0F, 1.0F, 13.0F, 10.0F)
            .m_171514_(116, 104)
            .m_171481_(11.0F, -33.0F, 1.0F, 1.0F, 13.0F, 21.0F)
            .m_171514_(160, 104)
            .m_171481_(-12.0F, -33.0F, 1.0F, 1.0F, 13.0F, 21.0F)
            .m_171514_(64, 234)
            .m_171481_(-8.0F, -32.0F, 25.0F, 16.0F, 10.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_()
            .m_171514_(236, 174)
            .m_171481_(1.0F, -20.5F, -0.5F, 9.0F, 20.0F, 1.0F)
            .m_171514_(0, 198)
            .m_171481_(-10.0F, -20.5F, -0.5F, 9.0F, 20.0F, 1.0F),
         PartPose.m_171423_(0.0F, -12.0F, -23.0F, -0.541F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 256, 448);
   }

   public void pose(float rotorAngle, float tailAngle) {
      this.rotor.f_104204_ = rotorAngle;
      this.tailRotor.f_104203_ = tailAngle;
   }

   public void setSkin(int skin) {
      this.police.f_104207_ = skin == 1;
      this.fire.f_104207_ = skin == 2;
      this.news.f_104207_ = skin == 3;
      this.barsOn = skin == 1 || skin == 2;
      this.bar.f_104207_ = this.barsOn;
      this.sirenBtn.f_104207_ = this.barsOn;
      this.setBarPhase(-2);
   }

   public void setBarPhase(int phase) {
      this.barRed.f_104207_ = this.barsOn && (phase == -2 || phase == 0);
      this.barBlue.f_104207_ = this.barsOn && (phase == -2 || phase == 1);
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(HelicopterEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
