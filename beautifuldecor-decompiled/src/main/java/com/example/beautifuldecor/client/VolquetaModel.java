package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VolquetaEntity;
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

public class VolquetaModel extends EntityModel<VolquetaEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "volqueta"), "main");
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
   private final ModelPart bed;
   private final ModelPart loadSand;
   private final ModelPart loadGravel;
   private final ModelPart loadAsphalt;
   private final ModelPart loadConcrete;

   public VolquetaModel(ModelPart root) {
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
      this.bed = this.body.m_171324_("bed");
      this.loadSand = this.bed.m_171324_("load_sand");
      this.loadGravel = this.bed.m_171324_("load_gravel");
      this.loadAsphalt = this.bed.m_171324_("load_asphalt");
      this.loadConcrete = this.bed.m_171324_("load_concrete");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(6.0F, -14.0F, -44.0F, 4.0F, 4.0F, 96.0F)
            .m_171514_(200, 0)
            .m_171481_(-10.0F, -14.0F, -44.0F, 4.0F, 4.0F, 96.0F)
            .m_171514_(0, 418)
            .m_171481_(-10.0F, -13.0F, -38.0F, 20.0F, 3.0F, 4.0F)
            .m_171514_(48, 418)
            .m_171481_(-10.0F, -13.0F, 44.0F, 20.0F, 3.0F, 4.0F)
            .m_171514_(448, 256)
            .m_171481_(9.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .m_171514_(0, 330)
            .m_171481_(-11.0F, -22.0F, -38.0F, 2.0F, 14.0F, 16.0F)
            .m_171514_(148, 404)
            .m_171481_(-16.0F, -13.0F, -49.0F, 32.0F, 5.0F, 5.0F)
            .m_171514_(442, 418)
            .m_171481_(-4.0F, -11.0F, -50.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(368, 330)
            .m_171481_(13.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .m_171514_(416, 330)
            .m_171481_(-17.0F, -22.0F, -44.0F, 4.0F, 6.0F, 20.0F)
            .m_171514_(456, 382)
            .m_171481_(14.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .m_171514_(0, 404)
            .m_171481_(-17.0F, -12.0F, -34.0F, 3.0F, 2.0F, 12.0F)
            .m_171514_(256, 382)
            .m_171481_(-16.0F, -24.0F, -44.0F, 32.0F, 10.0F, 4.0F)
            .m_171514_(362, 404)
            .m_171481_(-10.0F, -23.0F, -45.0F, 20.0F, 8.0F, 1.0F)
            .m_171514_(280, 418)
            .m_171481_(11.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(290, 418)
            .m_171481_(-15.0F, -21.0F, -45.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(96, 418)
            .m_171481_(-16.0F, -38.0F, -44.0F, 32.0F, 2.0F, 4.0F)
            .m_171514_(208, 382)
            .m_171481_(14.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .m_171514_(220, 382)
            .m_171481_(-16.0F, -36.0F, -44.0F, 2.0F, 12.0F, 4.0F)
            .m_171514_(152, 330)
            .m_171481_(14.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .m_171514_(192, 330)
            .m_171481_(-16.0F, -24.0F, -40.0F, 2.0F, 10.0F, 18.0F)
            .m_171514_(232, 382)
            .m_171481_(14.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .m_171514_(244, 382)
            .m_171481_(-16.0F, -36.0F, -24.0F, 2.0F, 12.0F, 4.0F)
            .m_171514_(310, 418)
            .m_171481_(16.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(320, 418)
            .m_171481_(-17.0F, -21.0F, -29.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(476, 418)
            .m_171481_(14.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(488, 418)
            .m_171481_(-18.0F, -31.0F, -43.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(128, 404)
            .m_171481_(18.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .m_171514_(138, 404)
            .m_171481_(-20.0F, -34.0F, -44.0F, 2.0F, 8.0F, 3.0F)
            .m_171514_(36, 330)
            .m_171481_(-16.0F, -40.0F, -46.0F, 32.0F, 2.0F, 26.0F)
            .m_171514_(168, 418)
            .m_171481_(-14.0F, -38.0F, -48.0F, 28.0F, 2.0F, 4.0F)
            .m_171514_(300, 330)
            .m_171481_(-16.0F, -38.0F, -20.0F, 32.0F, 24.0F, 2.0F)
            .m_171514_(0, 360)
            .m_171481_(-14.0F, -14.0F, -40.0F, 28.0F, 2.0F, 20.0F)
            .m_171514_(222, 404)
            .m_171481_(-14.0F, -24.0F, -40.0F, 28.0F, 6.0F, 4.0F)
            .m_171514_(286, 404)
            .m_171481_(3.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(30, 404)
            .m_171481_(3.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(232, 418)
            .m_171481_(5.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(318, 404)
            .m_171481_(-11.0F, -18.0F, -34.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(50, 404)
            .m_171481_(-11.0F, -30.0F, -26.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(244, 418)
            .m_171481_(-9.0F, -34.0F, -26.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(300, 418)
            .m_171481_(6.0F, -25.0F, -38.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(500, 418)
            .m_171481_(1.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(506, 418)
            .m_171481_(-3.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(0, 425)
            .m_171481_(-7.0F, -27.0F, -37.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(392, 382)
            .m_171481_(-12.0F, -16.0F, 44.0F, 24.0F, 6.0F, 8.0F)
            .m_171514_(256, 418)
            .m_171481_(10.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .m_171514_(268, 418)
            .m_171481_(-15.0F, -19.0F, 52.0F, 5.0F, 5.0F, 1.0F)
            .m_171514_(404, 418)
            .m_171481_(-4.0F, -11.0F, 52.0F, 8.0F, 3.0F, 1.0F)
            .m_171514_(404, 404)
            .m_171481_(-15.0F, -12.0F, 50.0F, 30.0F, 4.0F, 4.0F)
            .m_171514_(96, 360)
            .m_171481_(8.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F)
            .m_171514_(152, 360)
            .m_171481_(-16.0F, -16.0F, 14.0F, 8.0F, 2.0F, 20.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0",
         CubeListBuilder.m_171558_().m_171514_(208, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(244, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(280, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(316, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(0, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(26, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(52, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(78, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-11.0F, -8.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0",
         CubeListBuilder.m_171558_().m_171514_(352, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(388, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(424, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(460, 360).m_171481_(-6.0F, -8.0F, -3.0F, 12.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-13.5F, -8.0F, -30.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(104, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(130, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(156, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(182, 382).m_171481_(-3.5F, -8.0F, -3.0F, 7.0F, 16.0F, 6.0F),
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
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(7.0F, -26.0F, -34.0F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(422, 418)
            .m_171481_(-4.0F, -5.0F, -1.0F, 8.0F, 1.0F, 2.0F)
            .m_171514_(460, 418)
            .m_171481_(-3.0F, 4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .m_171514_(350, 404)
            .m_171481_(4.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .m_171514_(356, 404)
            .m_171481_(-5.0F, -4.0F, -1.0F, 1.0F, 8.0F, 2.0F)
            .m_171514_(330, 418)
            .m_171481_(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_bed = p_body.m_171599_(
         "bed",
         CubeListBuilder.m_171558_()
            .m_171514_(180, 256)
            .m_171481_(-15.0F, -2.0F, -66.0F, 30.0F, 2.0F, 66.0F)
            .m_171514_(0, 100)
            .m_171481_(15.0F, -16.0F, -66.0F, 2.0F, 16.0F, 66.0F)
            .m_171514_(136, 100)
            .m_171481_(-17.0F, -16.0F, -66.0F, 2.0F, 16.0F, 66.0F)
            .m_171514_(372, 256)
            .m_171481_(-17.0F, -26.0F, -70.0F, 34.0F, 26.0F, 4.0F)
            .m_171514_(328, 382)
            .m_171481_(-15.0F, -14.0F, 0.0F, 30.0F, 12.0F, 2.0F)
            .m_171514_(340, 418)
            .m_171481_(-15.0F, -16.0F, -66.0F, 30.0F, 2.0F, 2.0F),
         PartPose.m_171419_(0.0F, -16.0F, 50.0F)
      );
      PartDefinition p_load_sand = p_bed.m_171599_(
         "load_sand",
         CubeListBuilder.m_171558_().m_171514_(272, 100).m_171481_(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.m_171419_(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_gravel = p_bed.m_171599_(
         "load_gravel",
         CubeListBuilder.m_171558_().m_171514_(0, 182).m_171481_(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.m_171419_(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_asphalt = p_bed.m_171599_(
         "load_asphalt",
         CubeListBuilder.m_171558_().m_171514_(180, 182).m_171481_(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.m_171419_(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_load_concrete = p_bed.m_171599_(
         "load_concrete",
         CubeListBuilder.m_171558_().m_171514_(0, 256).m_171481_(-14.0F, -12.0F, -31.0F, 28.0F, 12.0F, 62.0F),
         PartPose.m_171419_(0.0F, -2.0F, -33.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(70, 404)
            .m_171481_(-14.0F, -36.0F, -44.0F, 28.0F, 12.0F, 1.0F)
            .m_171514_(232, 330)
            .m_171481_(14.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(266, 330)
            .m_171481_(-15.0F, -36.0F, -40.0F, 1.0F, 12.0F, 16.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 512, 512);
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

   public void setTilt(float tilt) {
      this.bed.f_104203_ = -tilt * 0.733F;
   }

   public void setLoad(int kind, float fill) {
      this.loadSand.f_104207_ = kind == 1 && fill > 0.0F;
      this.loadGravel.f_104207_ = kind == 2 && fill > 0.0F;
      this.loadAsphalt.f_104207_ = kind == 3 && fill > 0.0F;
      this.loadConcrete.f_104207_ = kind == 4 && fill > 0.0F;
      float y = Math.max(0.05F, fill);
      this.loadSand.f_233554_ = y;
      this.loadGravel.f_233554_ = y;
      this.loadAsphalt.f_233554_ = y;
      this.loadConcrete.f_233554_ = y;
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void setupAnim(VolquetaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
