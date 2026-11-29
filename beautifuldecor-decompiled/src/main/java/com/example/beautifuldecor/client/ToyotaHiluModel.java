package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ToyotaHiluEntity;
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

public class ToyotaHiluModel extends EntityModel<ToyotaHiluEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "toyota_hilu"), "main");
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

   public ToyotaHiluModel(ModelPart root) {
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
            .m_171481_(-12.0F, -5.0F, -40.0F, 24.0F, 2.0F, 82.0F)
            .m_171514_(268, 120)
            .m_171481_(8.0F, -20.0F, -33.0F, 2.0F, 15.0F, 14.0F)
            .m_171514_(300, 120)
            .m_171481_(-10.0F, -20.0F, -33.0F, 2.0F, 15.0F, 14.0F)
            .m_171514_(332, 120)
            .m_171481_(8.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .m_171514_(0, 151)
            .m_171481_(-10.0F, -20.0F, 17.0F, 2.0F, 15.0F, 14.0F)
            .m_171514_(168, 180)
            .m_171481_(-12.0F, -19.0F, -40.0F, 24.0F, 11.0F, 7.0F)
            .m_171514_(88, 180)
            .m_171481_(-12.0F, -22.0F, -40.0F, 24.0F, 3.0F, 16.0F)
            .m_171514_(288, 230)
            .m_171481_(-12.0F, -22.0F, -24.0F, 24.0F, 3.0F, 4.0F)
            .m_171514_(264, 84)
            .m_171481_(12.0F, -22.0F, -40.0F, 3.0F, 10.0F, 21.0F)
            .m_171514_(312, 84)
            .m_171481_(-15.0F, -22.0F, -40.0F, 3.0F, 10.0F, 21.0F)
            .m_171514_(206, 218)
            .m_171481_(12.0F, -12.0F, -40.0F, 3.0F, 4.0F, 7.0F)
            .m_171514_(226, 218)
            .m_171481_(-15.0F, -12.0F, -40.0F, 3.0F, 4.0F, 7.0F)
            .m_171514_(132, 218)
            .m_171481_(-15.0F, -8.0F, -43.0F, 30.0F, 4.0F, 7.0F)
            .m_171514_(218, 230)
            .m_171481_(-9.0F, -18.0F, -41.0F, 18.0F, 7.0F, 1.0F)
            .m_171514_(112, 240)
            .m_171481_(9.0F, -19.0F, -41.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(122, 240)
            .m_171481_(-13.0F, -19.0F, -41.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(246, 240)
            .m_171481_(-4.0F, -6.0F, -44.0F, 8.0F, 2.0F, 1.0F)
            .m_171514_(0, 120)
            .m_171481_(13.0F, -17.0F, -18.0F, 2.0F, 11.0F, 20.0F)
            .m_171514_(44, 120)
            .m_171481_(-15.0F, -17.0F, -18.0F, 2.0F, 11.0F, 20.0F)
            .m_171514_(188, 151)
            .m_171481_(13.0F, -17.0F, 4.0F, 2.0F, 11.0F, 14.0F)
            .m_171514_(220, 151)
            .m_171481_(-15.0F, -17.0F, 4.0F, 2.0F, 11.0F, 14.0F)
            .m_171514_(312, 201)
            .m_171481_(13.0F, -17.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .m_171514_(320, 201)
            .m_171481_(-15.0F, -17.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .m_171514_(328, 201)
            .m_171481_(13.0F, -28.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .m_171514_(336, 201)
            .m_171481_(-15.0F, -28.0F, 2.0F, 2.0F, 11.0F, 2.0F)
            .m_171514_(230, 180)
            .m_171481_(13.0F, -28.0F, 18.0F, 2.0F, 16.0F, 2.0F)
            .m_171514_(238, 180)
            .m_171481_(-15.0F, -28.0F, 18.0F, 2.0F, 16.0F, 2.0F)
            .m_171514_(0, 84)
            .m_171481_(13.0F, -30.0F, -14.0F, 2.0F, 2.0F, 34.0F)
            .m_171514_(72, 84)
            .m_171481_(-15.0F, -30.0F, -14.0F, 2.0F, 2.0F, 34.0F)
            .m_171514_(152, 240)
            .m_171481_(15.0F, -13.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(162, 240)
            .m_171481_(-16.0F, -13.0F, -3.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(172, 240)
            .m_171481_(15.0F, -13.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(182, 240)
            .m_171481_(-16.0F, -13.0F, 13.0F, 1.0F, 1.0F, 4.0F)
            .m_171514_(292, 240)
            .m_171481_(13.0F, -23.0F, -19.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(300, 240)
            .m_171481_(-15.0F, -23.0F, -19.0F, 2.0F, 1.0F, 2.0F)
            .m_171514_(256, 230)
            .m_171481_(15.0F, -25.0F, -19.0F, 2.0F, 5.0F, 3.0F)
            .m_171514_(266, 230)
            .m_171481_(-17.0F, -25.0F, -19.0F, 2.0F, 5.0F, 3.0F)
            .m_171514_(144, 84)
            .m_171481_(-13.0F, -30.0F, -14.0F, 26.0F, 1.0F, 34.0F)
            .m_171514_(180, 120)
            .m_171481_(13.0F, -21.0F, 20.0F, 2.0F, 9.0F, 20.0F)
            .m_171514_(224, 120)
            .m_171481_(-15.0F, -21.0F, 20.0F, 2.0F, 9.0F, 20.0F)
            .m_171514_(32, 151)
            .m_171481_(12.0F, -21.0F, 20.0F, 1.0F, 8.0F, 20.0F)
            .m_171514_(74, 151)
            .m_171481_(-13.0F, -21.0F, 20.0F, 1.0F, 8.0F, 20.0F)
            .m_171514_(0, 180)
            .m_171481_(-12.0F, -13.0F, 20.0F, 24.0F, 1.0F, 20.0F)
            .m_171514_(0, 230)
            .m_171481_(-12.0F, -21.0F, 20.0F, 24.0F, 8.0F, 2.0F)
            .m_171514_(310, 218)
            .m_171481_(-13.0F, -21.0F, 40.0F, 26.0F, 8.0F, 2.0F)
            .m_171514_(132, 240)
            .m_171481_(10.0F, -19.0F, 42.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(142, 240)
            .m_171481_(-14.0F, -19.0F, 42.0F, 4.0F, 5.0F, 1.0F)
            .m_171514_(212, 240)
            .m_171481_(-4.0F, -12.0F, 42.0F, 8.0F, 3.0F, 1.0F)
            .m_171514_(154, 230)
            .m_171481_(-14.0F, -11.0F, 41.0F, 28.0F, 5.0F, 4.0F)
            .m_171514_(88, 120)
            .m_171481_(-12.0F, -12.0F, 20.0F, 24.0F, 7.0F, 22.0F)
            .m_171514_(212, 0)
            .m_171481_(-12.0F, -5.0F, -20.0F, 24.0F, 1.0F, 38.0F)
            .m_171514_(0, 240)
            .m_171481_(-12.0F, -18.0F, 18.0F, 24.0F, 5.0F, 2.0F)
            .m_171514_(0, 218)
            .m_171481_(-12.0F, -15.0F, -19.0F, 24.0F, 5.0F, 7.0F)
            .m_171514_(246, 180)
            .m_171481_(-2.0F, -11.0F, -10.0F, 4.0F, 5.0F, 12.0F)
            .m_171514_(90, 230)
            .m_171481_(2.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(220, 201)
            .m_171481_(2.0F, -20.0F, 0.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(52, 240)
            .m_171481_(4.0F, -24.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(122, 230)
            .m_171481_(-10.0F, -8.0F, -8.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(240, 201)
            .m_171481_(-10.0F, -20.0F, 0.0F, 8.0F, 12.0F, 2.0F)
            .m_171514_(64, 240)
            .m_171481_(-8.0F, -24.0F, 0.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(246, 218)
            .m_171481_(-12.0F, -8.0F, 6.0F, 24.0F, 2.0F, 8.0F)
            .m_171514_(260, 201)
            .m_171481_(-12.0F, -19.0F, 16.0F, 24.0F, 11.0F, 2.0F)
            .m_171514_(76, 240)
            .m_171481_(-8.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(88, 240)
            .m_171481_(-2.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(100, 240)
            .m_171481_(4.0F, -23.0F, 16.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(230, 240)
            .m_171481_(-3.0F, -27.0F, -12.0F, 6.0F, 2.0F, 2.0F)
            .m_171514_(202, 240)
            .m_171481_(5.0F, -14.0F, -13.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(308, 240)
            .m_171481_(1.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(314, 240)
            .m_171481_(-3.0F, -17.0F, -12.0F, 2.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_wheel_rl = p_body.m_171599_("wheel_rl", CubeListBuilder.m_171558_(), PartPose.m_171419_(12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rl_t0 = p_wheel_rl.m_171599_(
         "wheel_rl_t0", CubeListBuilder.m_171558_().m_171514_(278, 180).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t1 = p_wheel_rl.m_171599_(
         "wheel_rl_t1",
         CubeListBuilder.m_171558_().m_171514_(298, 180).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t2 = p_wheel_rl.m_171599_(
         "wheel_rl_t2",
         CubeListBuilder.m_171558_().m_171514_(318, 180).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rl_t3 = p_wheel_rl.m_171599_(
         "wheel_rl_t3",
         CubeListBuilder.m_171558_().m_171514_(338, 180).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_l = p_body.m_171599_("steer_l", CubeListBuilder.m_171558_(), PartPose.m_171419_(12.5F, -6.0F, -26.0F));
      PartDefinition p_wheel_fl = p_steer_l.m_171599_("wheel_fl", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fl_t0 = p_wheel_fl.m_171599_(
         "wheel_fl_t0", CubeListBuilder.m_171558_().m_171514_(358, 180).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t1 = p_wheel_fl.m_171599_(
         "wheel_fl_t1",
         CubeListBuilder.m_171558_().m_171514_(0, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t2 = p_wheel_fl.m_171599_(
         "wheel_fl_t2",
         CubeListBuilder.m_171558_().m_171514_(20, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fl_t3 = p_wheel_fl.m_171599_(
         "wheel_fl_t3",
         CubeListBuilder.m_171558_().m_171514_(40, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr = p_body.m_171599_("wheel_rr", CubeListBuilder.m_171558_(), PartPose.m_171419_(-12.5F, -6.0F, 24.0F));
      PartDefinition p_wheel_rr_t0 = p_wheel_rr.m_171599_(
         "wheel_rr_t0", CubeListBuilder.m_171558_().m_171514_(60, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t1 = p_wheel_rr.m_171599_(
         "wheel_rr_t1",
         CubeListBuilder.m_171558_().m_171514_(80, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t2 = p_wheel_rr.m_171599_(
         "wheel_rr_t2",
         CubeListBuilder.m_171558_().m_171514_(100, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_rr_t3 = p_wheel_rr.m_171599_(
         "wheel_rr_t3",
         CubeListBuilder.m_171558_().m_171514_(120, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_steer_r = p_body.m_171599_("steer_r", CubeListBuilder.m_171558_(), PartPose.m_171419_(-12.5F, -6.0F, -26.0F));
      PartDefinition p_wheel_fr = p_steer_r.m_171599_("wheel_fr", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 0.0F, 0.0F));
      PartDefinition p_wheel_fr_t0 = p_wheel_fr.m_171599_(
         "wheel_fr_t0", CubeListBuilder.m_171558_().m_171514_(140, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t1 = p_wheel_fr.m_171599_(
         "wheel_fr_t1",
         CubeListBuilder.m_171558_().m_171514_(160, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t2 = p_wheel_fr.m_171599_(
         "wheel_fr_t2",
         CubeListBuilder.m_171558_().m_171514_(180, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_wheel_fr_t3 = p_wheel_fr.m_171599_(
         "wheel_fr_t3",
         CubeListBuilder.m_171558_().m_171514_(200, 201).m_171481_(-2.5F, -6.0F, -2.5F, 5.0F, 12.0F, 5.0F),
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
            .m_171514_(116, 218)
            .m_171481_(13.0F, -10.0F, -1.0F, 2.0F, 10.0F, 2.0F)
            .m_171514_(124, 218)
            .m_171481_(-15.0F, -10.0F, -1.0F, 2.0F, 10.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -20.0F, -0.852F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_tilt = p_body.m_171599_(
         "steering_tilt", CubeListBuilder.m_171558_(), PartPose.m_171423_(6.0F, -16.0F, -11.0F, -0.559F, 0.0F, 0.0F)
      );
      PartDefinition p_steering_wheel = p_steering_tilt.m_171599_(
         "steering_wheel",
         CubeListBuilder.m_171558_()
            .m_171514_(264, 240)
            .m_171481_(-3.0F, -4.0F, -1.0F, 6.0F, 1.0F, 2.0F)
            .m_171514_(280, 240)
            .m_171481_(-2.0F, 2.0F, -1.0F, 4.0F, 1.0F, 2.0F)
            .m_171514_(276, 230)
            .m_171481_(3.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(282, 230)
            .m_171481_(-4.0F, -3.0F, -1.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(192, 240)
            .m_171481_(-1.0F, -2.0F, -1.0F, 3.0F, 3.0F, 2.0F),
         PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(116, 151)
            .m_171481_(13.0F, -28.0F, -15.0F, 1.0F, 11.0F, 17.0F)
            .m_171514_(152, 151)
            .m_171481_(-14.0F, -28.0F, -15.0F, 1.0F, 11.0F, 17.0F)
            .m_171514_(252, 151)
            .m_171481_(13.0F, -28.0F, 4.0F, 1.0F, 11.0F, 14.0F)
            .m_171514_(282, 151)
            .m_171481_(-14.0F, -28.0F, 4.0F, 1.0F, 11.0F, 14.0F)
            .m_171514_(52, 230)
            .m_171481_(-9.0F, -27.0F, 18.0F, 18.0F, 9.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.m_171599_(
         "ws_glass",
         CubeListBuilder.m_171558_().m_171514_(62, 218).m_171481_(-13.0F, -10.8F, -0.5F, 26.0F, 11.0F, 1.0F),
         PartPose.m_171423_(0.0F, -22.0F, -20.0F, -0.852F, 0.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 384, 384);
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

   public void setupAnim(ToyotaHiluEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
