package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.FurdNoFiestaEntity;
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

public class FurdNoFiestaModel extends EntityModel<FurdNoFiestaEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "furd_nofiesta"), "main");
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final ModelPart wheelFl;
   private final ModelPart wheelFr;
   private final ModelPart wheelRl;
   private final ModelPart wheelRr;
   private final ModelPart steerL;
   private final ModelPart steerR;
   private final ModelPart steeringWheel;
   private final ModelPart police;
   private final ModelPart delivery;
   private final ModelPart construction;
   private final ModelPart fire;
   private final ModelPart bar;
   private final ModelPart barRed;
   private final ModelPart barBlue;
   private final ModelPart sirenBtn;
   private boolean barsOn;

   public FurdNoFiestaModel(ModelPart root) {
      this.root = root;
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.steerL = this.body.m_171324_("steer_l");
      this.steerR = this.body.m_171324_("steer_r");
      this.wheelFl = this.steerL.m_171324_("wheel_fl");
      this.wheelFr = this.steerR.m_171324_("wheel_fr");
      this.wheelRl = this.body.m_171324_("wheel_rl");
      this.wheelRr = this.body.m_171324_("wheel_rr");
      this.steeringWheel = this.body.m_171324_("steering_tilt").m_171324_("steering_wheel");
      this.police = this.body.m_171324_("police");
      this.delivery = this.body.m_171324_("delivery");
      this.construction = this.body.m_171324_("construction");
      this.fire = this.body.m_171324_("fire");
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
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -4.0F, -32.0F, 24.0F, 1.0F, 62.0F)
            .m_171514_(84, 132)
            .m_171481_(7.0F, -14.0F, -26.0F, 2.0F, 9.0F, 12.0F)
            .m_171514_(112, 132)
            .m_171481_(-9.0F, -14.0F, -26.0F, 2.0F, 9.0F, 12.0F)
            .m_171514_(140, 132)
            .m_171481_(7.0F, -14.0F, 13.0F, 2.0F, 9.0F, 12.0F)
            .m_171514_(168, 132)
            .m_171481_(-9.0F, -14.0F, 13.0F, 2.0F, 9.0F, 12.0F)
            .m_171514_(186, 187)
            .m_171481_(-12.0F, -11.0F, -32.0F, 24.0F, 6.0F, 6.0F)
            .m_171514_(0, 132)
            .m_171481_(-12.0F, -14.0F, -32.0F, 24.0F, 3.0F, 18.0F)
            .m_171514_(170, 106)
            .m_171481_(12.0F, -14.0F, -32.0F, 2.0F, 4.0F, 18.0F)
            .m_171514_(210, 106)
            .m_171481_(-14.0F, -14.0F, -32.0F, 2.0F, 4.0F, 18.0F)
            .m_171514_(216, 201)
            .m_171481_(12.0F, -10.0F, -32.0F, 2.0F, 5.0F, 6.0F)
            .m_171514_(232, 201)
            .m_171481_(-14.0F, -10.0F, -32.0F, 2.0F, 5.0F, 6.0F)
            .m_171514_(84, 232)
            .m_171481_(-13.0F, -7.0F, -33.0F, 26.0F, 3.0F, 3.0F)
            .m_171514_(52, 239)
            .m_171481_(-6.0F, -11.0F, -33.0F, 12.0F, 4.0F, 1.0F)
            .m_171514_(78, 239)
            .m_171481_(7.0F, -12.0F, -33.0F, 5.0F, 4.0F, 1.0F)
            .m_171514_(90, 239)
            .m_171481_(-12.0F, -12.0F, -33.0F, 5.0F, 4.0F, 1.0F)
            .m_171514_(214, 239)
            .m_171481_(-4.0F, -6.0F, -34.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(0, 232)
            .m_171481_(-12.0F, -14.0F, -14.0F, 24.0F, 3.0F, 4.0F)
            .m_171514_(98, 106)
            .m_171481_(12.0F, -14.0F, -14.0F, 2.0F, 9.0F, 16.0F)
            .m_171514_(134, 106)
            .m_171481_(-14.0F, -14.0F, -14.0F, 2.0F, 9.0F, 16.0F)
            .m_171514_(52, 153)
            .m_171481_(12.0F, -14.0F, 4.0F, 2.0F, 9.0F, 9.0F)
            .m_171514_(74, 153)
            .m_171481_(-14.0F, -14.0F, 4.0F, 2.0F, 9.0F, 9.0F)
            .m_171514_(248, 201)
            .m_171481_(12.0F, -14.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(0, 213)
            .m_171481_(-14.0F, -14.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(162, 153)
            .m_171481_(12.0F, -14.0F, 13.0F, 2.0F, 4.0F, 12.0F)
            .m_171514_(190, 153)
            .m_171481_(-14.0F, -14.0F, 13.0F, 2.0F, 4.0F, 12.0F)
            .m_171514_(144, 213)
            .m_171481_(12.0F, -10.0F, 25.0F, 2.0F, 5.0F, 5.0F)
            .m_171514_(158, 213)
            .m_171481_(-14.0F, -10.0F, 25.0F, 2.0F, 5.0F, 5.0F)
            .m_171514_(172, 213)
            .m_171481_(12.0F, -14.0F, 25.0F, 2.0F, 4.0F, 5.0F)
            .m_171514_(186, 213)
            .m_171481_(-14.0F, -14.0F, 25.0F, 2.0F, 4.0F, 5.0F)
            .m_171514_(8, 213)
            .m_171481_(12.0F, -23.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(16, 213)
            .m_171481_(-14.0F, -23.0F, 2.0F, 2.0F, 9.0F, 2.0F)
            .m_171514_(40, 201)
            .m_171481_(12.0F, -23.0F, 17.0F, 2.0F, 9.0F, 3.0F)
            .m_171514_(50, 201)
            .m_171481_(-14.0F, -23.0F, 17.0F, 2.0F, 9.0F, 3.0F)
            .m_171514_(200, 213)
            .m_171481_(12.0F, -20.0F, 20.0F, 2.0F, 6.0F, 3.0F)
            .m_171514_(210, 213)
            .m_171481_(-14.0F, -20.0F, 20.0F, 2.0F, 6.0F, 3.0F)
            .m_171514_(166, 232)
            .m_171481_(12.0F, -17.0F, 23.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(176, 232)
            .m_171481_(-14.0F, -17.0F, 23.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(132, 63)
            .m_171481_(12.0F, -24.0F, -2.0F, 2.0F, 2.0F, 25.0F)
            .m_171514_(186, 63)
            .m_171481_(-14.0F, -24.0F, -2.0F, 2.0F, 2.0F, 25.0F)
            .m_171514_(138, 239)
            .m_171481_(14.0F, -12.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(148, 239)
            .m_171481_(-15.0F, -12.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(158, 239)
            .m_171481_(14.0F, -12.0F, 8.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(168, 239)
            .m_171481_(-15.0F, -12.0F, 8.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(28, 244)
            .m_171481_(14.0F, -15.0F, -10.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(34, 244)
            .m_171481_(-15.0F, -15.0F, -10.0F, 1.0F, 1.0F, 2.0F)
            .m_171514_(62, 224)
            .m_171481_(15.0F, -17.0F, -11.0F, 2.0F, 4.0F, 4.0F)
            .m_171514_(74, 224)
            .m_171481_(-17.0F, -17.0F, -11.0F, 2.0F, 4.0F, 4.0F)
            .m_171514_(0, 106)
            .m_171481_(-12.0F, -24.0F, -2.0F, 24.0F, 1.0F, 25.0F)
            .m_171514_(0, 173)
            .m_171481_(-12.0F, -15.0F, 25.0F, 24.0F, 9.0F, 5.0F)
            .m_171514_(186, 232)
            .m_171481_(-12.0F, -16.0F, 24.0F, 24.0F, 1.0F, 4.0F)
            .m_171514_(56, 232)
            .m_171481_(6.0F, -14.0F, 30.0F, 6.0F, 6.0F, 1.0F)
            .m_171514_(70, 232)
            .m_171481_(-12.0F, -14.0F, 30.0F, 6.0F, 6.0F, 1.0F)
            .m_171514_(232, 239)
            .m_171481_(-4.0F, -10.0F, 30.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(98, 224)
            .m_171481_(-13.0F, -7.0F, 29.0F, 26.0F, 3.0F, 4.0F)
            .m_171514_(0, 239)
            .m_171481_(-11.0F, -25.0F, 22.0F, 22.0F, 1.0F, 4.0F)
            .m_171514_(158, 224)
            .m_171481_(-12.0F, -6.0F, 25.0F, 24.0F, 2.0F, 5.0F)
            .m_171514_(0, 63)
            .m_171481_(-12.0F, -5.0F, -14.0F, 24.0F, 1.0F, 42.0F)
            .m_171514_(116, 187)
            .m_171481_(-12.0F, -6.0F, 19.0F, 24.0F, 1.0F, 11.0F)
            .m_171514_(0, 224)
            .m_171481_(-12.0F, -15.0F, 19.0F, 24.0F, 1.0F, 7.0F)
            .m_171514_(60, 201)
            .m_171481_(-12.0F, -12.0F, -10.0F, 24.0F, 4.0F, 7.0F)
            .m_171514_(90, 187)
            .m_171481_(-2.0F, -9.0F, -3.0F, 4.0F, 4.0F, 9.0F)
            .m_171514_(80, 213)
            .m_171481_(2.0F, -7.0F, -2.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(0, 201)
            .m_171481_(2.0F, -17.0F, 6.0F, 8.0F, 10.0F, 2.0F)
            .m_171514_(142, 232)
            .m_171481_(4.0F, -21.0F, 6.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(112, 213)
            .m_171481_(-10.0F, -7.0F, -2.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(20, 201)
            .m_171481_(-10.0F, -17.0F, 6.0F, 8.0F, 10.0F, 2.0F)
            .m_171514_(154, 232)
            .m_171481_(-8.0F, -21.0F, 6.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(24, 213)
            .m_171481_(-10.0F, -7.0F, 9.0F, 20.0F, 2.0F, 8.0F)
            .m_171514_(172, 201)
            .m_171481_(-10.0F, -16.0F, 17.0F, 20.0F, 9.0F, 2.0F)
            .m_171514_(102, 239)
            .m_171481_(-8.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .m_171514_(114, 239)
            .m_171481_(-2.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .m_171514_(126, 239)
            .m_171481_(4.0F, -19.0F, 17.0F, 4.0F, 3.0F, 2.0F)
            .m_171514_(198, 239)
            .m_171481_(-3.0F, -22.0F, -2.0F, 6.0F, 2.0F, 2.0F)
            .m_171514_(188, 239)
            .m_171481_(5.0F, -10.0F, -6.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(40, 244)
            .m_171481_(1.0F, -11.0F, -4.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(46, 244)
            .m_171481_(-3.0F, -11.0F, -4.0F, 2.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(11.5F, -5.0F, 19.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(58, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(76, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(94, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(112, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(11.5F, -5.0F, -20.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(130, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(148, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(166, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(184, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-11.5F, -5.0F, 19.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(202, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(220, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(238, 173).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(0, 187).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-11.5F, -5.0F, -20.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(18, 187).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(36, 187).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(54, 187).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(72, 187).m_171481_(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_police = p_body.m_171599_("police", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_delivery = p_body.m_171599_("delivery", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_construction = p_body.m_171599_("construction", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_fire = p_body.m_171599_("fire", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar = p_body.m_171599_("bar", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_red = p_body.m_171599_("bar_red", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_bar_blue = p_body.m_171599_("bar_blue", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_siren_btn = p_body.m_171599_("siren_btn", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_ws_frame = p_body.m_171599_(
         "ws_frame",
         CubeListBuilder.m_171558_()
            .m_171514_(96, 153)
            .m_171481_(12.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F)
            .m_171514_(104, 153)
            .m_171481_(-14.0F, -15.0F, -1.0F, 2.0F, 15.0F, 2.0F),
         PartPose.m_171423_(0.0F, -14.0F, -12.0F, -0.927F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(6.0F, -11.5F, -3.0F, -0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 244)
            .m_171481_(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .m_171514_(16, 244)
            .m_171481_(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(86, 224)
            .m_171481_(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(92, 224)
            .m_171481_(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(178, 239)
            .m_171481_(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 153)
            .m_171481_(12.0F, -22.0F, -10.0F, 1.0F, 8.0F, 12.0F)
            .m_171514_(26, 153)
            .m_171481_(-13.0F, -22.0F, -10.0F, 1.0F, 8.0F, 12.0F)
            .m_171514_(196, 132)
            .m_171481_(12.0F, -22.0F, 4.0F, 1.0F, 8.0F, 13.0F)
            .m_171514_(224, 132)
            .m_171481_(-13.0F, -22.0F, 4.0F, 1.0F, 8.0F, 13.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_().m_171514_(112, 153).m_171481_(-12.0F, -15.0F, -0.5F, 24.0F, 15.0F, 1.0F),
         PartPose.m_171423_(0.0F, -14.0F, -12.0F, -0.927F, 0.0F, 0.0F)
      );
      PartDefinition p_rear_glass = p_glass.m_171599_(
         "rear_glass",
         CubeListBuilder.m_171558_().m_171514_(122, 201).m_171481_(-12.0F, -10.0F, -0.5F, 24.0F, 10.0F, 1.0F),
         PartPose.m_171423_(0.0F, -15.0F, 26.0F, 0.644F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 256, 256);
   }

   public void pose(float wheelRot, float steerRot) {
      this.wheelFl.f_104203_ = wheelRot;
      this.wheelFr.f_104203_ = wheelRot;
      this.wheelRl.f_104203_ = wheelRot;
      this.wheelRr.f_104203_ = wheelRot;
      this.steerL.f_104204_ = steerRot;
      this.steerR.f_104204_ = steerRot;
      this.steeringWheel.f_104205_ = -steerRot * 2.5F;
   }

   public void setSkin(int skin) {
      this.police.f_104207_ = skin == 1;
      this.delivery.f_104207_ = skin == 2;
      this.construction.f_104207_ = skin == 3;
      this.fire.f_104207_ = skin == 4;
      this.barsOn = skin == 1 || skin == 4;
      this.bar.f_104207_ = this.barsOn;
      this.sirenBtn.f_104207_ = this.barsOn || skin == 5;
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

   public void setupAnim(FurdNoFiestaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
