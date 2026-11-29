package com.example.beautifuldecor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class TrainCarModel extends EntityModel<Entity> {
   public static final float SCALE = 2.0F;
   private static final Map<String, float[]> RATIOS = new HashMap<>();
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final List<ModelPart> wheels = new ArrayList<>();
   private final float[] ratio;

   public static ModelLayerLocation layer(String id) {
      return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", id), "main");
   }

   public static LayerDefinition create(String id) {
      return switch (id) {
         case "freight_loco" -> createFreightLocoLayer();
         case "coal_wagon" -> createCoalWagonLayer();
         case "food_wagon" -> createFoodWagonLayer();
         case "mineral_wagon" -> createMineralWagonLayer();
         case "steam_classic" -> createSteamClassicLayer();
         case "steam_modern" -> createSteamModernLayer();
         case "coach_low" -> createCoachLowLayer();
         case "coach_mid" -> createCoachMidLayer();
         case "coach_high" -> createCoachHighLayer();
         case "metro_head" -> createMetroHeadLayer();
         case "metro_car" -> createMetroCarLayer();
         default -> throw new IllegalArgumentException(id);
      };
   }

   public TrainCarModel(ModelPart root, String id) {
      this.root = root;
      this.body = root.m_171324_("body");
      this.glass = root.m_171324_("glass");
      this.ratio = RATIOS.get(id);

      for (int i = 0; this.body.m_233562_("w" + i); i++) {
         this.wheels.add(this.body.m_171324_("w" + i));
      }
   }

   private static LayerDefinition createFreightLocoLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(470, 321)
            .m_171481_(-9.0F, -7.0F, 29.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(566, 321)
            .m_171488_(3.0F, -7.0F, 30.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(566, 321)
            .m_171488_(-4.0F, -7.0F, 30.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(470, 321)
            .m_171481_(-9.0F, -7.0F, -59.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(566, 321)
            .m_171488_(3.0F, -7.0F, -58.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(566, 321)
            .m_171488_(-4.0F, -7.0F, -58.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(310, 377)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(310, 377)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(406, 377)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(310, 377)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(310, 377)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(406, 377)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(0, 321)
            .m_171481_(-8.0F, -6.0F, -26.0F, 16.0F, 4.0F, 52.0F)
            .m_171514_(360, 0)
            .m_171481_(-12.0F, -12.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(136, 321)
            .m_171481_(11.0F, -22.0F, 48.0F, 1.0F, 10.0F, 32.0F)
            .m_171514_(404, 321)
            .m_171481_(11.0F, -36.0F, 48.0F, 1.0F, 3.0F, 32.0F)
            .m_171514_(978, 321)
            .m_171481_(11.0F, -33.0F, 74.0F, 1.0F, 11.0F, 6.0F)
            .m_171514_(978, 321)
            .m_171481_(11.0F, -33.0F, 48.0F, 1.0F, 11.0F, 6.0F)
            .m_171514_(0, 163)
            .m_171481_(12.0F, -19.0F, -74.0F, 1.0F, 4.0F, 154.0F)
            .m_171514_(136, 321)
            .m_171481_(-12.0F, -22.0F, 48.0F, 1.0F, 10.0F, 32.0F)
            .m_171514_(404, 321)
            .m_171481_(-12.0F, -36.0F, 48.0F, 1.0F, 3.0F, 32.0F)
            .m_171514_(978, 321)
            .m_171481_(-12.0F, -33.0F, 74.0F, 1.0F, 11.0F, 6.0F)
            .m_171514_(978, 321)
            .m_171481_(-12.0F, -33.0F, 48.0F, 1.0F, 11.0F, 6.0F)
            .m_171514_(0, 163)
            .m_171481_(-13.0F, -19.0F, -74.0F, 1.0F, 4.0F, 154.0F)
            .m_171514_(770, 321)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 24.0F, 1.0F)
            .m_171514_(138, 377)
            .m_171481_(-11.0F, -22.0F, 48.0F, 22.0F, 10.0F, 1.0F)
            .m_171514_(444, 377)
            .m_171481_(-11.0F, -36.0F, 48.0F, 22.0F, 2.0F, 1.0F)
            .m_171514_(202, 321)
            .m_171481_(-13.0F, -38.0F, 46.0F, 26.0F, 2.0F, 36.0F)
            .m_171514_(326, 321)
            .m_171481_(10.0F, -39.0F, 46.0F, 3.0F, 1.0F, 36.0F)
            .m_171514_(326, 321)
            .m_171481_(-13.0F, -39.0F, 46.0F, 3.0F, 1.0F, 36.0F)
            .m_171514_(930, 321)
            .m_171481_(-5.0F, -41.0F, 56.0F, 10.0F, 3.0F, 14.0F)
            .m_171514_(624, 321)
            .m_171481_(-11.0F, -13.0F, 49.0F, 22.0F, 1.0F, 30.0F)
            .m_171514_(70, 377)
            .m_171481_(-9.0F, -21.0F, 50.0F, 18.0F, 8.0F, 4.0F)
            .m_171514_(332, 377)
            .m_171481_(-9.0F, -22.0F, 50.0F, 18.0F, 1.0F, 4.0F)
            .m_171514_(376, 377)
            .m_171481_(-2.0F, -23.0F, 50.0F, 4.0F, 1.0F, 4.0F)
            .m_171514_(436, 377)
            .m_171481_(-1.0F, -25.0F, 51.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(490, 377)
            .m_171488_(-8.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(490, 377)
            .m_171481_(-5.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(490, 377)
            .m_171488_(4.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(490, 377)
            .m_171488_(7.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(392, 377)
            .m_171481_(5.0F, -23.0F, 50.0F, 3.0F, 1.0F, 4.0F)
            .m_171514_(328, 377)
            .m_171481_(6.0F, -28.0F, 52.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(392, 377)
            .m_171481_(-8.0F, -23.0F, 50.0F, 3.0F, 1.0F, 4.0F)
            .m_171514_(328, 377)
            .m_171481_(-7.0F, -28.0F, 52.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(0, 377)
            .m_171481_(3.0F, -22.0F, 62.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(282, 377)
            .m_171481_(3.0F, -30.0F, 68.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(0, 377)
            .m_171481_(-9.0F, -22.0F, 62.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(282, 377)
            .m_171481_(-9.0F, -30.0F, 68.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(254, 377)
            .m_171481_(-3.0F, -36.0F, 58.0F, 6.0F, 1.0F, 8.0F)
            .m_171514_(892, 321)
            .m_171481_(-9.0F, -30.0F, 78.0F, 18.0F, 17.0F, 1.0F)
            .m_171514_(310, 163)
            .m_171481_(-10.0F, -22.0F, -60.0F, 20.0F, 10.0F, 108.0F)
            .m_171514_(778, 163)
            .m_171481_(-8.0F, -24.0F, -52.0F, 16.0F, 2.0F, 92.0F)
            .m_171514_(816, 321)
            .m_171481_(-11.0F, -22.0F, -74.0F, 22.0F, 10.0F, 14.0F)
            .m_171514_(188, 377)
            .m_171481_(-8.0F, -22.0F, -75.0F, 16.0F, 8.0F, 1.0F)
            .m_171514_(416, 377)
            .m_171488_(7.0F, -24.0F, -76.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(416, 377)
            .m_171488_(-10.0F, -24.0F, -76.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(426, 377)
            .m_171481_(6.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(426, 377)
            .m_171481_(-9.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(114, 377)
            .m_171481_(-3.0F, -30.0F, -6.0F, 6.0F, 6.0F, 6.0F)
            .m_171514_(222, 377)
            .m_171481_(-4.0F, -31.0F, -7.0F, 8.0F, 1.0F, 8.0F)
            .m_171514_(114, 377)
            .m_171481_(-3.0F, -30.0F, -30.0F, 6.0F, 6.0F, 6.0F)
            .m_171514_(222, 377)
            .m_171481_(-4.0F, -31.0F, -31.0F, 8.0F, 1.0F, 8.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, 43.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, 27.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, 11.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, -5.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, -21.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, -37.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(11.0F, -21.0F, -53.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(566, 163)
            .m_171481_(11.0F, -22.0F, -61.0F, 1.0F, 1.0F, 105.0F)
            .m_171514_(888, 321)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(888, 321)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(296, 377)
            .m_171488_(13.0F, -16.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(296, 377)
            .m_171488_(13.0F, -21.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(296, 377)
            .m_171488_(13.0F, -26.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, 43.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, 27.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, 11.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, -5.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, -21.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, -37.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(184, 377)
            .m_171481_(-12.0F, -21.0F, -53.0F, 1.0F, 9.0F, 1.0F)
            .m_171514_(566, 163)
            .m_171481_(-12.0F, -22.0F, -61.0F, 1.0F, 1.0F, 105.0F)
            .m_171514_(888, 321)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(888, 321)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(296, 377)
            .m_171488_(-14.0F, -16.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(296, 377)
            .m_171488_(-14.0F, -21.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(296, 377)
            .m_171488_(-14.0F, -26.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 54.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 54.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 34.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 34.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -34.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -34.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -54.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(320, 377).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -54.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(992, 321).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(728, 321)
            .m_171481_(11.0F, -33.0F, 54.0F, 1.0F, 11.0F, 20.0F)
            .m_171514_(728, 321)
            .m_171481_(-12.0F, -33.0F, 54.0F, 1.0F, 11.0F, 20.0F)
            .m_171514_(24, 377)
            .m_171481_(-11.0F, -34.0F, 48.0F, 22.0F, 12.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createCoalWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(226, 0)
            .m_171481_(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .m_171514_(378, 128)
            .m_171481_(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(474, 128)
            .m_171488_(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(474, 128)
            .m_171488_(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(378, 128)
            .m_171481_(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(474, 128)
            .m_171488_(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(474, 128)
            .m_171488_(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(624, 128)
            .m_171481_(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(624, 128)
            .m_171481_(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(642, 128)
            .m_171481_(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(624, 128)
            .m_171481_(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(624, 128)
            .m_171481_(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(642, 128)
            .m_171481_(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(490, 0)
            .m_171481_(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -27.0F, -56.0F, 1.0F, 16.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(10.0F, -28.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, 47.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, 33.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, 19.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, 5.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, -9.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, -23.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(12.0F, -27.0F, -37.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171481_(12.0F, -27.0F, -51.0F, 1.0F, 16.0F, 3.0F)
            .m_171514_(0, 128)
            .m_171481_(12.0F, -23.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -27.0F, -56.0F, 1.0F, 16.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(-12.0F, -28.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, 47.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, 33.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, 19.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, 5.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, -9.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, -23.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171488_(-13.0F, -27.0F, -37.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(532, 128)
            .m_171481_(-13.0F, -27.0F, -51.0F, 1.0F, 16.0F, 3.0F)
            .m_171514_(0, 128)
            .m_171481_(-13.0F, -23.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .m_171514_(540, 128)
            .m_171481_(-11.0F, -27.0F, -56.0F, 22.0F, 16.0F, 1.0F)
            .m_171514_(652, 128)
            .m_171488_(-12.0F, -28.0F, -57.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(540, 128)
            .m_171481_(-11.0F, -27.0F, 55.0F, 22.0F, 16.0F, 1.0F)
            .m_171514_(652, 128)
            .m_171488_(-12.0F, -28.0F, 55.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(194, 128)
            .m_171488_(8.0F, -11.0F, -44.0F, 4.0F, 4.0F, 88.0F, new CubeDeformation(0.05F))
            .m_171514_(194, 128)
            .m_171488_(-12.0F, -11.0F, -44.0F, 4.0F, 4.0F, 88.0F, new CubeDeformation(0.05F))
            .m_171514_(586, 128)
            .m_171481_(13.0F, -27.0F, 51.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(586, 128)
            .m_171481_(13.0F, -27.0F, 46.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(610, 128)
            .m_171488_(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(13.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(586, 128)
            .m_171481_(13.0F, -27.0F, -47.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(586, 128)
            .m_171481_(13.0F, -27.0F, -52.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(610, 128)
            .m_171488_(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(13.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(586, 128)
            .m_171481_(-14.0F, -27.0F, 51.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(586, 128)
            .m_171481_(-14.0F, -27.0F, 46.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(586, 128)
            .m_171481_(-14.0F, -27.0F, -47.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(586, 128)
            .m_171481_(-14.0F, -27.0F, -52.0F, 1.0F, 16.0F, 1.0F)
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(610, 128)
            .m_171488_(-14.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(634, 128).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(590, 128).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_("glass", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 24.0F, 0.0F));
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createFoodWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .m_171514_(0, 115)
            .m_171481_(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(96, 115)
            .m_171488_(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(96, 115)
            .m_171488_(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(0, 115)
            .m_171481_(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(96, 115)
            .m_171488_(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(96, 115)
            .m_171488_(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(244, 115)
            .m_171481_(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(244, 115)
            .m_171481_(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(262, 115)
            .m_171481_(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(244, 115)
            .m_171481_(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(244, 115)
            .m_171481_(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(262, 115)
            .m_171481_(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(490, 0)
            .m_171481_(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .m_171514_(264, 0)
            .m_171481_(11.0F, -14.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .m_171514_(264, 0)
            .m_171481_(11.0F, -18.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(11.0F, -21.0F, -56.0F, 1.0F, 2.0F, 112.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, 54.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, 40.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, 26.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, 12.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, -2.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, -16.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, -30.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(12.0F, -22.0F, -44.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(264, 0)
            .m_171481_(-12.0F, -14.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .m_171514_(264, 0)
            .m_171481_(-12.0F, -18.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(-12.0F, -21.0F, -56.0F, 1.0F, 2.0F, 112.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, 54.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, 40.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, 26.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, 12.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, -2.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, -16.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, -30.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(220, 115)
            .m_171481_(-13.0F, -22.0F, -44.0F, 1.0F, 11.0F, 2.0F)
            .m_171514_(154, 115)
            .m_171481_(-11.0F, -29.0F, -56.0F, 22.0F, 18.0F, 1.0F)
            .m_171514_(272, 115)
            .m_171481_(-12.0F, -30.0F, -57.0F, 24.0F, 1.0F, 2.0F)
            .m_171514_(154, 115)
            .m_171481_(-11.0F, -29.0F, 55.0F, 22.0F, 18.0F, 1.0F)
            .m_171514_(272, 115)
            .m_171481_(-12.0F, -30.0F, 55.0F, 24.0F, 1.0F, 2.0F)
            .m_171514_(226, 115)
            .m_171481_(13.0F, -21.0F, 51.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(226, 115)
            .m_171481_(13.0F, -21.0F, 46.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(230, 115)
            .m_171488_(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(230, 115)
            .m_171488_(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(226, 115)
            .m_171481_(13.0F, -21.0F, -47.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(226, 115)
            .m_171481_(13.0F, -21.0F, -52.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(230, 115)
            .m_171488_(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(230, 115)
            .m_171488_(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(226, 115)
            .m_171481_(-14.0F, -21.0F, 51.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(226, 115)
            .m_171481_(-14.0F, -21.0F, 46.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(230, 115)
            .m_171488_(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(230, 115)
            .m_171488_(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(226, 115)
            .m_171481_(-14.0F, -21.0F, -47.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(226, 115)
            .m_171481_(-14.0F, -21.0F, -52.0F, 1.0F, 10.0F, 1.0F)
            .m_171514_(230, 115)
            .m_171488_(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(230, 115)
            .m_171488_(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(254, 115).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(200, 115).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_("glass", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 24.0F, 0.0F));
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createMineralWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(226, 0)
            .m_171481_(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .m_171514_(194, 132)
            .m_171481_(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(290, 132)
            .m_171488_(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(290, 132)
            .m_171488_(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(194, 132)
            .m_171481_(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(290, 132)
            .m_171488_(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(290, 132)
            .m_171488_(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(446, 132)
            .m_171481_(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(446, 132)
            .m_171481_(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(464, 132)
            .m_171481_(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(446, 132)
            .m_171481_(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(446, 132)
            .m_171481_(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(464, 132)
            .m_171481_(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(490, 0)
            .m_171481_(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -31.0F, -56.0F, 1.0F, 20.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(10.0F, -32.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, 47.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, 33.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, 19.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, 5.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, -9.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, -23.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(12.0F, -31.0F, -37.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171481_(12.0F, -31.0F, -51.0F, 1.0F, 20.0F, 3.0F)
            .m_171514_(0, 132)
            .m_171481_(12.0F, -25.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -31.0F, -56.0F, 1.0F, 20.0F, 112.0F)
            .m_171514_(762, 0)
            .m_171481_(-12.0F, -32.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, 47.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, 33.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, 19.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, 5.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, -9.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, -23.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171488_(-13.0F, -31.0F, -37.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .m_171514_(348, 132)
            .m_171481_(-13.0F, -31.0F, -51.0F, 1.0F, 20.0F, 3.0F)
            .m_171514_(0, 132)
            .m_171481_(-13.0F, -25.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .m_171514_(362, 132)
            .m_171481_(-11.0F, -31.0F, -56.0F, 22.0F, 20.0F, 1.0F)
            .m_171514_(474, 132)
            .m_171488_(-12.0F, -32.0F, -57.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(362, 132)
            .m_171481_(-11.0F, -31.0F, 55.0F, 22.0F, 20.0F, 1.0F)
            .m_171514_(474, 132)
            .m_171488_(-12.0F, -32.0F, 55.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(11.0F, -31.0F, 26.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(-12.0F, -31.0F, 26.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(11.0F, -31.0F, -2.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(-12.0F, -31.0F, -2.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(11.0F, -31.0F, -30.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(356, 132)
            .m_171488_(-12.0F, -31.0F, -30.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(408, 132)
            .m_171481_(13.0F, -31.0F, 51.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(408, 132)
            .m_171481_(13.0F, -31.0F, 46.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(432, 132)
            .m_171488_(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -30.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(408, 132)
            .m_171481_(13.0F, -31.0F, -47.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(408, 132)
            .m_171481_(13.0F, -31.0F, -52.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(432, 132)
            .m_171488_(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(13.0F, -30.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(408, 132)
            .m_171481_(-14.0F, -31.0F, 51.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(408, 132)
            .m_171481_(-14.0F, -31.0F, 46.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -30.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(408, 132)
            .m_171481_(-14.0F, -31.0F, -47.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(408, 132)
            .m_171481_(-14.0F, -31.0F, -52.0F, 1.0F, 20.0F, 1.0F)
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(432, 132)
            .m_171488_(-14.0F, -30.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(456, 132).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(412, 132).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_("glass", CubeListBuilder.m_171558_(), PartPose.m_171419_(0.0F, 24.0F, 0.0F));
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createSteamClassicLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-10.0F, -11.0F, -86.0F, 20.0F, 3.0F, 130.0F)
            .m_171514_(540, 133)
            .m_171481_(-10.0F, -9.0F, 46.0F, 20.0F, 3.0F, 42.0F)
            .m_171514_(78, 195)
            .m_171481_(7.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .m_171514_(152, 195)
            .m_171481_(8.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .m_171514_(434, 195)
            .m_171481_(11.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .m_171514_(78, 195)
            .m_171481_(-8.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .m_171514_(152, 195)
            .m_171481_(-9.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .m_171514_(434, 195)
            .m_171481_(-14.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .m_171514_(414, 0)
            .m_171488_(-12.0F, -12.0F, -20.0F, 24.0F, 2.0F, 64.0F, new CubeDeformation(0.05F))
            .m_171514_(300, 0)
            .m_171481_(11.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .m_171514_(0, 133)
            .m_171481_(11.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .m_171514_(344, 195)
            .m_171481_(11.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(344, 195)
            .m_171481_(11.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(114, 133)
            .m_171481_(12.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F)
            .m_171514_(300, 0)
            .m_171481_(-12.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .m_171514_(0, 133)
            .m_171481_(-12.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .m_171514_(344, 195)
            .m_171481_(-12.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(344, 195)
            .m_171481_(-12.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(114, 133)
            .m_171481_(-13.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F)
            .m_171514_(590, 0)
            .m_171481_(-13.0F, -46.0F, -22.0F, 26.0F, 2.0F, 62.0F)
            .m_171514_(766, 0)
            .m_171481_(10.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .m_171514_(766, 0)
            .m_171481_(-13.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .m_171514_(314, 133)
            .m_171481_(-11.0F, -13.0F, -19.0F, 22.0F, 1.0F, 54.0F)
            .m_171514_(366, 195)
            .m_171481_(-8.0F, -28.0F, -19.0F, 16.0F, 15.0F, 6.0F)
            .m_171514_(752, 195)
            .m_171481_(-2.0F, -31.0F, -18.0F, 4.0F, 3.0F, 4.0F)
            .m_171514_(840, 195)
            .m_171481_(-2.0F, -24.0F, -13.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(890, 195)
            .m_171481_(-1.0F, -23.0F, -11.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(882, 195)
            .m_171481_(-7.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(882, 195)
            .m_171481_(4.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(746, 195)
            .m_171481_(5.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(746, 195)
            .m_171481_(-6.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(604, 195)
            .m_171481_(3.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(732, 195)
            .m_171481_(3.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(604, 195)
            .m_171481_(-9.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(732, 195)
            .m_171481_(-9.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(862, 195)
            .m_171481_(6.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(862, 195)
            .m_171481_(-9.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(410, 195)
            .m_171481_(-3.0F, -47.0F, -76.0F, 6.0F, 14.0F, 6.0F)
            .m_171514_(680, 195)
            .m_171481_(-4.0F, -49.0F, -77.0F, 8.0F, 2.0F, 8.0F)
            .m_171514_(468, 195)
            .m_171481_(-4.0F, -43.0F, -44.0F, 8.0F, 10.0F, 8.0F)
            .m_171514_(628, 195)
            .m_171481_(-3.0F, -40.0F, -58.0F, 6.0F, 7.0F, 6.0F)
            .m_171514_(712, 195)
            .m_171481_(-3.0F, -40.0F, -82.0F, 6.0F, 5.0F, 4.0F)
            .m_171514_(550, 195)
            .m_171481_(-8.0F, -30.0F, -85.0F, 16.0F, 15.0F, 1.0F)
            .m_171514_(228, 133)
            .m_171481_(11.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .m_171514_(796, 133)
            .m_171488_(10.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .m_171514_(884, 133)
            .m_171481_(12.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .m_171514_(228, 133)
            .m_171481_(-12.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .m_171514_(796, 133)
            .m_171488_(-12.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .m_171514_(884, 133)
            .m_171481_(-13.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .m_171514_(664, 133)
            .m_171481_(-12.0F, -11.0F, 46.0F, 24.0F, 2.0F, 42.0F)
            .m_171514_(254, 195)
            .m_171481_(-11.0F, -34.0F, 46.0F, 22.0F, 23.0F, 1.0F)
            .m_171514_(504, 195)
            .m_171481_(-11.0F, -26.0F, 87.0F, 22.0F, 15.0F, 1.0F)
            .m_171514_(652, 195)
            .m_171488_(-2.0F, -11.0F, 36.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.05F))
            .m_171514_(500, 195)
            .m_171488_(12.0F, -28.0F, 49.0F, 1.0F, 16.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(464, 195)
            .m_171481_(13.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(464, 195)
            .m_171481_(13.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(768, 195)
            .m_171488_(13.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(768, 195)
            .m_171488_(13.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(768, 195)
            .m_171488_(13.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(464, 195)
            .m_171481_(-14.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(464, 195)
            .m_171481_(-14.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(768, 195)
            .m_171488_(-14.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(768, 195)
            .m_171488_(-14.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(768, 195)
            .m_171488_(-14.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(852, 195)
            .m_171481_(-7.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(852, 195)
            .m_171481_(5.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(872, 195)
            .m_171481_(-1.0F, -9.0F, 88.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(852, 195)
            .m_171481_(-7.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(852, 195)
            .m_171481_(5.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(872, 195)
            .m_171481_(-1.0F, -9.0F, -89.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(782, 195)
            .m_171481_(-10.0F, -8.0F, -91.0F, 20.0F, 3.0F, 3.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t2 = p_w0.m_171599_(
         "w0_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t2 = p_w1.m_171599_(
         "w1_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t2 = p_w2.m_171599_(
         "w2_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t2 = p_w3.m_171599_(
         "w3_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t2 = p_w4.m_171599_(
         "w4_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t2 = p_w5.m_171599_(
         "w5_t2",
         CubeListBuilder.m_171558_().m_171514_(222, 195).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w8 = p_body.m_171599_(
         "w8", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w8_t0 = p_w8.m_171599_(
         "w8_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w8_t1 = p_w8.m_171599_(
         "w8_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w9 = p_body.m_171599_(
         "w9", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w9_t0 = p_w9.m_171599_(
         "w9_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w9_t1 = p_w9.m_171599_(
         "w9_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w10 = p_body.m_171599_(
         "w10", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w10_t0 = p_w10.m_171599_(
         "w10_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w10_t1 = p_w10.m_171599_(
         "w10_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w11 = p_body.m_171599_(
         "w11", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w11_t0 = p_w11.m_171599_(
         "w11_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w11_t1 = p_w11.m_171599_(
         "w11_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w12 = p_body.m_171599_(
         "w12", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w12_t0 = p_w12.m_171599_(
         "w12_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w12_t1 = p_w12.m_171599_(
         "w12_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w13 = p_body.m_171599_(
         "w13", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w13_t0 = p_w13.m_171599_(
         "w13_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w13_t1 = p_w13.m_171599_(
         "w13_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w14 = p_body.m_171599_(
         "w14", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w14_t0 = p_w14.m_171599_(
         "w14_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w14_t1 = p_w14.m_171599_(
         "w14_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w15 = p_body.m_171599_(
         "w15", CubeListBuilder.m_171558_().m_171514_(828, 195).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w15_t0 = p_w15.m_171599_(
         "w15_t0", CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w15_t1 = p_w15.m_171599_(
         "w15_t1",
         CubeListBuilder.m_171558_().m_171514_(584, 195).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_boiler_r0 = p_body.m_171599_(
         "boiler_r0",
         CubeListBuilder.m_171558_().m_171514_(896, 0).m_171481_(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.m_171419_(0.0F, -22.0F, -42.0F)
      );
      PartDefinition p_boiler_r1 = p_body.m_171599_(
         "boiler_r1",
         CubeListBuilder.m_171558_().m_171514_(896, 0).m_171481_(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.m_171423_(0.0F, -22.0F, -42.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_boiler_r2 = p_body.m_171599_(
         "boiler_r2",
         CubeListBuilder.m_171558_().m_171514_(896, 0).m_171481_(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.m_171423_(0.0F, -22.0F, -42.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_smokebox_r0 = p_body.m_171599_(
         "smokebox_r0",
         CubeListBuilder.m_171558_().m_171514_(0, 195).m_171481_(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.m_171419_(0.0F, -22.0F, -74.0F)
      );
      PartDefinition p_smokebox_r1 = p_body.m_171599_(
         "smokebox_r1",
         CubeListBuilder.m_171558_().m_171514_(0, 195).m_171481_(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.m_171423_(0.0F, -22.0F, -74.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_smokebox_r2 = p_body.m_171599_(
         "smokebox_r2",
         CubeListBuilder.m_171558_().m_171514_(0, 195).m_171481_(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.m_171423_(0.0F, -22.0F, -74.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band28_r0 = p_body.m_171599_(
         "band28_r0",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171419_(0.0F, -22.0F, -28.0F)
      );
      PartDefinition p_band28_r1 = p_body.m_171599_(
         "band28_r1",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -28.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band28_r2 = p_body.m_171599_(
         "band28_r2",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -28.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band44_r0 = p_body.m_171599_(
         "band44_r0",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171419_(0.0F, -22.0F, -44.0F)
      );
      PartDefinition p_band44_r1 = p_body.m_171599_(
         "band44_r1",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -44.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band44_r2 = p_body.m_171599_(
         "band44_r2",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -44.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band58_r0 = p_body.m_171599_(
         "band58_r0",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171419_(0.0F, -22.0F, -58.0F)
      );
      PartDefinition p_band58_r1 = p_body.m_171599_(
         "band58_r1",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -58.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band58_r2 = p_body.m_171599_(
         "band58_r2",
         CubeListBuilder.m_171558_().m_171514_(300, 195).m_171481_(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.m_171423_(0.0F, -22.0F, -58.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(466, 133)
            .m_171481_(11.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F)
            .m_171514_(466, 133)
            .m_171481_(-12.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createSteamModernLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-10.0F, -11.0F, -86.0F, 20.0F, 3.0F, 130.0F)
            .m_171514_(202, 199)
            .m_171481_(-10.0F, -9.0F, 46.0F, 20.0F, 3.0F, 42.0F)
            .m_171514_(624, 199)
            .m_171481_(7.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .m_171514_(698, 199)
            .m_171481_(8.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .m_171514_(960, 199)
            .m_171481_(11.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .m_171514_(624, 199)
            .m_171481_(-8.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .m_171514_(698, 199)
            .m_171481_(-9.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .m_171514_(960, 199)
            .m_171481_(-14.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .m_171514_(0, 133)
            .m_171488_(-12.0F, -12.0F, -20.0F, 24.0F, 2.0F, 64.0F, new CubeDeformation(0.05F))
            .m_171514_(756, 0)
            .m_171481_(11.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .m_171514_(482, 133)
            .m_171481_(11.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .m_171514_(894, 199)
            .m_171481_(11.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(894, 199)
            .m_171481_(11.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(596, 133)
            .m_171488_(12.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F, new CubeDeformation(0.05F))
            .m_171514_(756, 0)
            .m_171481_(-12.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .m_171514_(482, 133)
            .m_171481_(-12.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .m_171514_(894, 199)
            .m_171481_(-12.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(894, 199)
            .m_171481_(-12.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .m_171514_(596, 133)
            .m_171488_(-13.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F, new CubeDeformation(0.05F))
            .m_171514_(176, 133)
            .m_171481_(-13.0F, -46.0F, -22.0F, 26.0F, 2.0F, 62.0F)
            .m_171514_(352, 133)
            .m_171481_(10.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .m_171514_(352, 133)
            .m_171481_(-13.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .m_171514_(796, 133)
            .m_171481_(-11.0F, -13.0F, -19.0F, 22.0F, 1.0F, 54.0F)
            .m_171514_(916, 199)
            .m_171481_(-8.0F, -28.0F, -19.0F, 16.0F, 15.0F, 6.0F)
            .m_171514_(226, 252)
            .m_171481_(-2.0F, -31.0F, -18.0F, 4.0F, 3.0F, 4.0F)
            .m_171514_(330, 252)
            .m_171481_(-2.0F, -24.0F, -13.0F, 4.0F, 4.0F, 2.0F)
            .m_171514_(380, 252)
            .m_171481_(-1.0F, -23.0F, -11.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(372, 252)
            .m_171481_(-7.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(372, 252)
            .m_171481_(4.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .m_171514_(220, 252)
            .m_171481_(5.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(220, 252)
            .m_171481_(-6.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .m_171514_(106, 252)
            .m_171481_(3.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(206, 252)
            .m_171481_(3.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(106, 252)
            .m_171481_(-9.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .m_171514_(206, 252)
            .m_171481_(-9.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(352, 252)
            .m_171481_(6.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(352, 252)
            .m_171481_(-9.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(604, 0)
            .m_171481_(-10.0F, -34.0F, -76.0F, 20.0F, 22.0F, 56.0F)
            .m_171514_(0, 199)
            .m_171481_(-7.0F, -37.0F, -70.0F, 14.0F, 3.0F, 50.0F)
            .m_171514_(800, 199)
            .m_171481_(-9.0F, -32.0F, -82.0F, 18.0F, 20.0F, 6.0F)
            .m_171514_(0, 252)
            .m_171481_(-7.0F, -28.0F, -86.0F, 14.0F, 14.0F, 4.0F)
            .m_171514_(186, 252)
            .m_171481_(-4.0F, -24.0F, -88.0F, 8.0F, 8.0F, 2.0F)
            .m_171514_(300, 0)
            .m_171481_(10.0F, -24.0F, -76.0F, 3.0F, 10.0F, 72.0F)
            .m_171514_(300, 0)
            .m_171481_(-13.0F, -24.0F, -76.0F, 3.0F, 10.0F, 72.0F)
            .m_171514_(450, 0)
            .m_171488_(12.0F, -22.0F, -80.0F, 1.0F, 4.0F, 76.0F, new CubeDeformation(0.1F))
            .m_171514_(450, 0)
            .m_171488_(-13.0F, -22.0F, -80.0F, 1.0F, 4.0F, 76.0F, new CubeDeformation(0.1F))
            .m_171514_(158, 252)
            .m_171481_(-3.0F, -39.0F, -64.0F, 6.0F, 2.0F, 8.0F)
            .m_171514_(302, 252)
            .m_171481_(-3.0F, -30.0F, -90.0F, 6.0F, 4.0F, 2.0F)
            .m_171514_(710, 133)
            .m_171481_(11.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .m_171514_(458, 199)
            .m_171488_(10.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .m_171514_(546, 199)
            .m_171481_(12.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .m_171514_(710, 133)
            .m_171481_(-12.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .m_171514_(458, 199)
            .m_171488_(-12.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .m_171514_(546, 199)
            .m_171481_(-13.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .m_171514_(326, 199)
            .m_171481_(-12.0F, -11.0F, 46.0F, 24.0F, 2.0F, 42.0F)
            .m_171514_(848, 199)
            .m_171481_(-11.0F, -34.0F, 46.0F, 22.0F, 23.0F, 1.0F)
            .m_171514_(40, 252)
            .m_171481_(-11.0F, -26.0F, 87.0F, 22.0F, 15.0F, 1.0F)
            .m_171514_(130, 252)
            .m_171488_(-2.0F, -11.0F, 36.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.05F))
            .m_171514_(36, 252)
            .m_171488_(12.0F, -28.0F, 49.0F, 1.0F, 16.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(990, 199)
            .m_171481_(13.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(990, 199)
            .m_171481_(13.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(242, 252)
            .m_171488_(13.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(242, 252)
            .m_171488_(13.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(242, 252)
            .m_171488_(13.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(990, 199)
            .m_171481_(-14.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(990, 199)
            .m_171481_(-14.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .m_171514_(242, 252)
            .m_171488_(-14.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(242, 252)
            .m_171488_(-14.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(242, 252)
            .m_171488_(-14.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(342, 252)
            .m_171481_(-7.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(342, 252)
            .m_171481_(5.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(362, 252)
            .m_171481_(-1.0F, -9.0F, 88.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(342, 252)
            .m_171481_(-7.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(342, 252)
            .m_171481_(5.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(362, 252)
            .m_171481_(-1.0F, -9.0F, -89.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(256, 252)
            .m_171481_(-10.0F, -8.0F, -91.0F, 20.0F, 3.0F, 3.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t2 = p_w0.m_171599_(
         "w0_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t2 = p_w1.m_171599_(
         "w1_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t2 = p_w2.m_171599_(
         "w2_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t2 = p_w3.m_171599_(
         "w3_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t2 = p_w4.m_171599_(
         "w4_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t2 = p_w5.m_171599_(
         "w5_t2",
         CubeListBuilder.m_171558_().m_171514_(768, 199).m_171481_(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w8 = p_body.m_171599_(
         "w8", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w8_t0 = p_w8.m_171599_(
         "w8_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w8_t1 = p_w8.m_171599_(
         "w8_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w9 = p_body.m_171599_(
         "w9", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w9_t0 = p_w9.m_171599_(
         "w9_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w9_t1 = p_w9.m_171599_(
         "w9_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w10 = p_body.m_171599_(
         "w10", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w10_t0 = p_w10.m_171599_(
         "w10_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w10_t1 = p_w10.m_171599_(
         "w10_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w11 = p_body.m_171599_(
         "w11", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w11_t0 = p_w11.m_171599_(
         "w11_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w11_t1 = p_w11.m_171599_(
         "w11_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w12 = p_body.m_171599_(
         "w12", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w12_t0 = p_w12.m_171599_(
         "w12_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w12_t1 = p_w12.m_171599_(
         "w12_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w13 = p_body.m_171599_(
         "w13", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w13_t0 = p_w13.m_171599_(
         "w13_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w13_t1 = p_w13.m_171599_(
         "w13_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w14 = p_body.m_171599_(
         "w14", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w14_t0 = p_w14.m_171599_(
         "w14_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w14_t1 = p_w14.m_171599_(
         "w14_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w15 = p_body.m_171599_(
         "w15", CubeListBuilder.m_171558_().m_171514_(318, 252).m_171481_(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w15_t0 = p_w15.m_171599_(
         "w15_t0", CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w15_t1 = p_w15.m_171599_(
         "w15_t1",
         CubeListBuilder.m_171558_().m_171514_(86, 252).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(128, 199)
            .m_171481_(11.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F)
            .m_171514_(128, 199)
            .m_171481_(-12.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 512);
   }

   private static LayerDefinition createCoachLowLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(644, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(670, 333)
            .m_171481_(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(766, 333)
            .m_171488_(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(766, 333)
            .m_171488_(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(670, 333)
            .m_171481_(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(766, 333)
            .m_171488_(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(766, 333)
            .m_171488_(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(80, 495)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(80, 495)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(98, 495)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(80, 495)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(80, 495)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(98, 495)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(0, 171)
            .m_171481_(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -22.0F, -80.0F, 1.0F, 11.0F, 160.0F)
            .m_171514_(322, 0)
            .m_171481_(11.0F, -36.0F, -80.0F, 1.0F, 5.0F, 160.0F)
            .m_171514_(824, 333)
            .m_171481_(11.0F, -31.0F, -80.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(824, 333)
            .m_171481_(11.0F, -31.0F, 62.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, 46.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, 30.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, 14.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, -2.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, -18.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, -34.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(11.0F, -31.0F, -50.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(356, 333)
            .m_171481_(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -22.0F, -80.0F, 1.0F, 11.0F, 160.0F)
            .m_171514_(322, 0)
            .m_171481_(-12.0F, -36.0F, -80.0F, 1.0F, 5.0F, 160.0F)
            .m_171514_(824, 333)
            .m_171481_(-12.0F, -31.0F, -80.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(824, 333)
            .m_171481_(-12.0F, -31.0F, 62.0F, 1.0F, 9.0F, 18.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, 46.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, 30.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, 14.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, -2.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, -18.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, -34.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(994, 333)
            .m_171481_(-12.0F, -31.0F, -50.0F, 1.0F, 9.0F, 4.0F)
            .m_171514_(356, 333)
            .m_171481_(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(862, 333)
            .m_171481_(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(908, 333)
            .m_171481_(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(862, 333)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(908, 333)
            .m_171481_(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(368, 171)
            .m_171481_(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 333)
            .m_171481_(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .m_171514_(0, 495)
            .m_171481_(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(0, 495)
            .m_171481_(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(970, 333)
            .m_171481_(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(970, 333)
            .m_171481_(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 495)
            .m_171488_(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(970, 333)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(970, 333)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 495)
            .m_171488_(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(970, 333)
            .m_171481_(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(970, 333)
            .m_171481_(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(970, 333)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(970, 333)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 495)
            .m_171488_(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(4.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(3.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(3.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(8.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(7.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(7.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-6.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-7.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-7.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .m_171514_(68, 495)
            .m_171481_(-10.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(24, 495)
            .m_171481_(-11.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(44, 495)
            .m_171481_(-11.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(90, 495).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(974, 333).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, 50.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, 34.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, 18.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, 2.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, -14.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, -30.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, -46.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(11.0F, -31.0F, -62.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, 50.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, 34.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, 18.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, 2.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, -14.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, -30.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, -46.0F, 1.0F, 9.0F, 12.0F)
            .m_171514_(944, 333)
            .m_171481_(-12.0F, -31.0F, -62.0F, 1.0F, 9.0F, 12.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 1024);
   }

   private static LayerDefinition createCoachMidLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(322, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(716, 332)
            .m_171481_(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(812, 332)
            .m_171488_(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(812, 332)
            .m_171488_(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(716, 332)
            .m_171481_(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(812, 332)
            .m_171488_(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(812, 332)
            .m_171488_(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(80, 494)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(80, 494)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(98, 494)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(80, 494)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(80, 494)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(98, 494)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(0, 170)
            .m_171481_(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -21.0F, -80.0F, 1.0F, 10.0F, 160.0F)
            .m_171514_(682, 0)
            .m_171481_(11.0F, -36.0F, -80.0F, 1.0F, 3.0F, 160.0F)
            .m_171514_(670, 332)
            .m_171481_(11.0F, -33.0F, -80.0F, 1.0F, 12.0F, 22.0F)
            .m_171514_(670, 332)
            .m_171481_(11.0F, -33.0F, 58.0F, 1.0F, 12.0F, 22.0F)
            .m_171514_(1010, 332)
            .m_171481_(11.0F, -33.0F, 38.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(11.0F, -33.0F, 18.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(11.0F, -33.0F, -2.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(11.0F, -33.0F, -22.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(11.0F, -33.0F, -42.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(356, 332)
            .m_171481_(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -21.0F, -80.0F, 1.0F, 10.0F, 160.0F)
            .m_171514_(682, 0)
            .m_171481_(-12.0F, -36.0F, -80.0F, 1.0F, 3.0F, 160.0F)
            .m_171514_(670, 332)
            .m_171481_(-12.0F, -33.0F, -80.0F, 1.0F, 12.0F, 22.0F)
            .m_171514_(670, 332)
            .m_171481_(-12.0F, -33.0F, 58.0F, 1.0F, 12.0F, 22.0F)
            .m_171514_(1010, 332)
            .m_171481_(-12.0F, -33.0F, 38.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(-12.0F, -33.0F, 18.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(-12.0F, -33.0F, -2.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(-12.0F, -33.0F, -22.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(1010, 332)
            .m_171481_(-12.0F, -33.0F, -42.0F, 1.0F, 12.0F, 4.0F)
            .m_171514_(356, 332)
            .m_171481_(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(904, 332)
            .m_171481_(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(950, 332)
            .m_171481_(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(904, 332)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(950, 332)
            .m_171481_(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(368, 170)
            .m_171481_(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 332)
            .m_171481_(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .m_171514_(10, 494)
            .m_171481_(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(10, 494)
            .m_171481_(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(986, 332)
            .m_171481_(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(986, 332)
            .m_171481_(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 494)
            .m_171488_(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(986, 332)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(986, 332)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 494)
            .m_171488_(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(986, 332)
            .m_171481_(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(986, 332)
            .m_171481_(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(986, 332)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(986, 332)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(54, 494)
            .m_171488_(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(68, 494)
            .m_171481_(4.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(3.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(3.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(3.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(8.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(7.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(7.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(7.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-6.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-7.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-7.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-7.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-10.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-11.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-11.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-11.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(4.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(3.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(3.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(3.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(8.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(7.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(7.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(7.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-6.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-7.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-7.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-7.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-10.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-11.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-11.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-11.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(4.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(3.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(3.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(3.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(8.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(7.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(7.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(7.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-6.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-7.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-7.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-7.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-10.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-11.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-11.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-11.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(4.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(3.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(3.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(3.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(8.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(7.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(7.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-6.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-7.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-7.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-10.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-11.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-11.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-11.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(4.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(3.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(3.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(3.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(8.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(7.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(7.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(7.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-6.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-7.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-7.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-7.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(68, 494)
            .m_171481_(-10.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(34, 494)
            .m_171481_(-11.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(0, 494)
            .m_171481_(-11.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(108, 494)
            .m_171481_(-11.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(90, 494).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(990, 332).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, 42.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, 22.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, 2.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, -18.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, -38.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(11.0F, -33.0F, -58.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, 42.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, 22.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, 2.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, -18.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, -38.0F, 1.0F, 12.0F, 16.0F)
            .m_171514_(870, 332)
            .m_171481_(-12.0F, -33.0F, -58.0F, 1.0F, 12.0F, 16.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 1024);
   }

   private static LayerDefinition createCoachHighLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(322, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(314, 493)
            .m_171481_(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(410, 493)
            .m_171488_(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(410, 493)
            .m_171488_(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(314, 493)
            .m_171481_(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(410, 493)
            .m_171488_(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(410, 493)
            .m_171488_(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(814, 493)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(814, 493)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(832, 493)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(814, 493)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(814, 493)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(832, 493)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(0, 169)
            .m_171481_(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .m_171514_(356, 331)
            .m_171481_(11.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .m_171514_(506, 493)
            .m_171481_(11.0F, -34.0F, -80.0F, 1.0F, 14.0F, 16.0F)
            .m_171514_(506, 493)
            .m_171481_(11.0F, -34.0F, 64.0F, 1.0F, 14.0F, 16.0F)
            .m_171514_(626, 493)
            .m_171481_(11.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(11.0F, -34.0F, 20.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(11.0F, -34.0F, -2.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(11.0F, -34.0F, -24.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(11.0F, -34.0F, -46.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(678, 331)
            .m_171481_(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(0, 493)
            .m_171481_(12.0F, -36.0F, -78.0F, 1.0F, 1.0F, 156.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .m_171514_(356, 331)
            .m_171481_(-12.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .m_171514_(506, 493)
            .m_171481_(-12.0F, -34.0F, -80.0F, 1.0F, 14.0F, 16.0F)
            .m_171514_(506, 493)
            .m_171481_(-12.0F, -34.0F, 64.0F, 1.0F, 14.0F, 16.0F)
            .m_171514_(626, 493)
            .m_171481_(-12.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(-12.0F, -34.0F, 20.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(-12.0F, -34.0F, -2.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(-12.0F, -34.0F, -24.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(626, 493)
            .m_171481_(-12.0F, -34.0F, -46.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(678, 331)
            .m_171481_(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(0, 493)
            .m_171481_(-13.0F, -36.0F, -78.0F, 1.0F, 1.0F, 156.0F)
            .m_171514_(540, 493)
            .m_171481_(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(586, 493)
            .m_171481_(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(540, 493)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(586, 493)
            .m_171481_(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(368, 169)
            .m_171481_(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 331)
            .m_171481_(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .m_171514_(656, 493)
            .m_171481_(-5.0F, -42.0F, 36.0F, 10.0F, 2.0F, 12.0F)
            .m_171514_(656, 493)
            .m_171481_(-5.0F, -42.0F, -8.0F, 10.0F, 2.0F, 12.0F)
            .m_171514_(656, 493)
            .m_171481_(-5.0F, -42.0F, -52.0F, 10.0F, 2.0F, 12.0F)
            .m_171514_(622, 493)
            .m_171481_(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(622, 493)
            .m_171481_(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(782, 493)
            .m_171488_(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(622, 493)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(622, 493)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(782, 493)
            .m_171488_(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(622, 493)
            .m_171481_(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(622, 493)
            .m_171481_(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(622, 493)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(622, 493)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(782, 493)
            .m_171488_(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, 47.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, 46.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, 52.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, 46.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, 47.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, 46.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, 52.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, 46.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, 38.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, 41.0F, 1.0F, 7.0F, 1.0F)
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, 25.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, 24.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, 30.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, 24.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, 25.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, 24.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, 30.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, 24.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, 16.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, 19.0F, 1.0F, 7.0F, 1.0F)
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, 3.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, 2.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, 8.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, 2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, 3.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, 2.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, 8.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, 2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, -6.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, -3.0F, 1.0F, 7.0F, 1.0F)
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, -19.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, -20.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, -14.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, -20.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, -19.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, -20.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, -14.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, -20.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, -28.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, -25.0F, 1.0F, 7.0F, 1.0F)
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, -41.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, -42.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, -36.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, -42.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, -41.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, -42.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, -36.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, -42.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, -50.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, -47.0F, 1.0F, 7.0F, 1.0F)
            .m_171514_(796, 493)
            .m_171481_(5.0F, -13.0F, -63.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(4.0F, -16.0F, -64.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(4.0F, -28.0F, -58.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(4.0F, -17.0F, -64.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(796, 493)
            .m_171481_(-10.0F, -13.0F, -63.0F, 5.0F, 2.0F, 4.0F)
            .m_171514_(716, 493)
            .m_171481_(-11.0F, -16.0F, -64.0F, 7.0F, 3.0F, 6.0F)
            .m_171514_(700, 493)
            .m_171481_(-11.0F, -28.0F, -58.0F, 7.0F, 12.0F, 1.0F)
            .m_171514_(742, 493)
            .m_171488_(-5.0F, -17.0F, -64.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(760, 493)
            .m_171481_(6.0F, -19.0F, -72.0F, 5.0F, 1.0F, 6.0F)
            .m_171514_(756, 493)
            .m_171481_(8.0F, -18.0F, -69.0F, 1.0F, 7.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(824, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(636, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, 46.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, 24.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, 2.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, -20.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, -42.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(11.0F, -34.0F, -64.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, 46.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, 24.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, 2.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, -20.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, -42.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(468, 493)
            .m_171481_(-12.0F, -34.0F, -64.0F, 1.0F, 14.0F, 18.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 1024);
   }

   private static LayerDefinition createMetroHeadLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(0, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(346, 297)
            .m_171481_(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(442, 297)
            .m_171488_(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(442, 297)
            .m_171488_(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(346, 297)
            .m_171481_(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(442, 297)
            .m_171488_(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(442, 297)
            .m_171488_(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(584, 419)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(584, 419)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(710, 419)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(584, 419)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(584, 419)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(710, 419)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(626, 0)
            .m_171481_(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 136.0F)
            .m_171514_(360, 0)
            .m_171481_(11.0F, -20.0F, -52.0F, 1.0F, 9.0F, 132.0F)
            .m_171514_(312, 163)
            .m_171481_(11.0F, -36.0F, -52.0F, 1.0F, 2.0F, 132.0F)
            .m_171514_(676, 297)
            .m_171481_(11.0F, -34.0F, 68.0F, 1.0F, 14.0F, 12.0F)
            .m_171514_(276, 297)
            .m_171481_(11.0F, -34.0F, -52.0F, 1.0F, 14.0F, 34.0F)
            .m_171514_(962, 297)
            .m_171481_(11.0F, -34.0F, 50.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(11.0F, -34.0F, 32.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(11.0F, -34.0F, 14.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(11.0F, -34.0F, -4.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(578, 163)
            .m_171481_(12.0F, -18.0F, -52.0F, 1.0F, 4.0F, 130.0F)
            .m_171514_(360, 0)
            .m_171481_(-12.0F, -20.0F, -52.0F, 1.0F, 9.0F, 132.0F)
            .m_171514_(312, 163)
            .m_171481_(-12.0F, -36.0F, -52.0F, 1.0F, 2.0F, 132.0F)
            .m_171514_(676, 297)
            .m_171481_(-12.0F, -34.0F, 68.0F, 1.0F, 14.0F, 12.0F)
            .m_171514_(276, 297)
            .m_171481_(-12.0F, -34.0F, -52.0F, 1.0F, 14.0F, 34.0F)
            .m_171514_(962, 297)
            .m_171481_(-12.0F, -34.0F, 50.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(-12.0F, -34.0F, 32.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(-12.0F, -34.0F, 14.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(962, 297)
            .m_171481_(-12.0F, -34.0F, -4.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(578, 163)
            .m_171481_(-13.0F, -18.0F, -52.0F, 1.0F, 4.0F, 130.0F)
            .m_171514_(630, 297)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(702, 297)
            .m_171481_(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(802, 297)
            .m_171481_(-11.0F, -22.0F, -60.0F, 22.0F, 11.0F, 8.0F)
            .m_171514_(194, 419)
            .m_171481_(-11.0F, -36.0F, -60.0F, 22.0F, 2.0F, 8.0F)
            .m_171514_(76, 419)
            .m_171481_(-10.0F, -19.0F, -66.0F, 20.0F, 8.0F, 6.0F)
            .m_171514_(350, 419)
            .m_171481_(-10.0F, -33.0F, -66.0F, 20.0F, 2.0F, 6.0F)
            .m_171514_(254, 419)
            .m_171481_(-8.0F, -16.0F, -71.0F, 16.0F, 5.0F, 5.0F)
            .m_171514_(402, 419)
            .m_171481_(-8.0F, -30.0F, -71.0F, 16.0F, 2.0F, 5.0F)
            .m_171514_(498, 419)
            .m_171481_(-6.0F, -13.0F, -75.0F, 12.0F, 2.0F, 4.0F)
            .m_171514_(530, 419)
            .m_171481_(-6.0F, -27.0F, -75.0F, 12.0F, 2.0F, 4.0F)
            .m_171514_(562, 419)
            .m_171481_(-4.0F, -14.0F, -78.0F, 8.0F, 3.0F, 3.0F)
            .m_171514_(658, 419)
            .m_171481_(-4.0F, -24.0F, -78.0F, 8.0F, 2.0F, 3.0F)
            .m_171514_(720, 419)
            .m_171481_(2.0F, -18.0F, -80.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(720, 419)
            .m_171481_(-5.0F, -18.0F, -80.0F, 3.0F, 3.0F, 2.0F)
            .m_171514_(740, 419)
            .m_171481_(-3.0F, -13.0F, -80.0F, 6.0F, 2.0F, 2.0F)
            .m_171514_(0, 163)
            .m_171481_(-12.0F, -38.0F, -52.0F, 24.0F, 2.0F, 132.0F)
            .m_171514_(0, 297)
            .m_171481_(-9.0F, -40.0F, -40.0F, 18.0F, 2.0F, 120.0F)
            .m_171514_(730, 419)
            .m_171488_(6.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(730, 419)
            .m_171488_(-9.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .m_171514_(500, 297)
            .m_171488_(-11.0F, -12.0F, -56.0F, 22.0F, 1.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(128, 419)
            .m_171481_(-9.0F, -21.0F, -52.0F, 18.0F, 9.0F, 4.0F)
            .m_171514_(614, 419)
            .m_171481_(-9.0F, -22.0F, -52.0F, 18.0F, 1.0F, 4.0F)
            .m_171514_(680, 419)
            .m_171481_(-2.0F, -23.0F, -52.0F, 4.0F, 1.0F, 4.0F)
            .m_171514_(756, 419)
            .m_171481_(-1.0F, -25.0F, -51.0F, 2.0F, 2.0F, 2.0F)
            .m_171514_(764, 419)
            .m_171488_(-8.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(764, 419)
            .m_171481_(-5.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F)
            .m_171514_(764, 419)
            .m_171488_(4.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(764, 419)
            .m_171488_(7.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .m_171514_(696, 419)
            .m_171481_(5.0F, -23.0F, -52.0F, 3.0F, 1.0F, 4.0F)
            .m_171514_(610, 419)
            .m_171481_(6.0F, -28.0F, -50.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(696, 419)
            .m_171481_(-8.0F, -23.0F, -52.0F, 3.0F, 1.0F, 4.0F)
            .m_171514_(610, 419)
            .m_171481_(-7.0F, -28.0F, -50.0F, 1.0F, 5.0F, 1.0F)
            .m_171514_(32, 419)
            .m_171481_(3.0F, -22.0F, -40.0F, 6.0F, 10.0F, 6.0F)
            .m_171514_(336, 419)
            .m_171481_(3.0F, -30.0F, -34.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(32, 419)
            .m_171481_(-9.0F, -22.0F, -40.0F, 6.0F, 10.0F, 6.0F)
            .m_171514_(336, 419)
            .m_171481_(-9.0F, -30.0F, -34.0F, 6.0F, 8.0F, 1.0F)
            .m_171514_(914, 297)
            .m_171481_(-4.0F, -42.0F, -22.0F, 8.0F, 2.0F, 16.0F)
            .m_171514_(296, 419)
            .m_171481_(-6.0F, -42.0F, 18.0F, 12.0F, 2.0F, 8.0F)
            .m_171514_(602, 419)
            .m_171481_(-1.0F, -46.0F, 22.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(602, 419)
            .m_171481_(-1.0F, -50.0F, 20.0F, 2.0F, 4.0F, 2.0F)
            .m_171514_(444, 419)
            .m_171481_(-7.0F, -51.0F, 18.0F, 14.0F, 1.0F, 6.0F)
            .m_171514_(798, 297)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(798, 297)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(484, 419)
            .m_171488_(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(484, 419)
            .m_171488_(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(484, 419)
            .m_171488_(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(798, 297)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(798, 297)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(484, 419)
            .m_171488_(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(484, 419)
            .m_171488_(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(484, 419)
            .m_171488_(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(594, 419).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(56, 419).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(600, 297)
            .m_171481_(11.0F, -34.0F, 54.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(11.0F, -34.0F, 36.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(11.0F, -34.0F, 18.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(11.0F, -34.0F, 0.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(11.0F, -34.0F, -18.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(-12.0F, -34.0F, 54.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(-12.0F, -34.0F, 36.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(-12.0F, -34.0F, 18.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(-12.0F, -34.0F, 0.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(600, 297)
            .m_171481_(-12.0F, -34.0F, -18.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(738, 297)
            .m_171481_(-11.0F, -34.0F, -60.0F, 22.0F, 12.0F, 8.0F)
            .m_171514_(862, 297)
            .m_171481_(-10.0F, -31.0F, -66.0F, 20.0F, 12.0F, 6.0F)
            .m_171514_(972, 297)
            .m_171481_(-8.0F, -28.0F, -71.0F, 16.0F, 12.0F, 5.0F)
            .m_171514_(0, 419)
            .m_171481_(-6.0F, -25.0F, -75.0F, 12.0F, 12.0F, 4.0F)
            .m_171514_(172, 419)
            .m_171481_(-4.0F, -22.0F, -78.0F, 8.0F, 8.0F, 3.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 1024);
   }

   private static LayerDefinition createMetroCarLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.m_171576_();
      PartDefinition p_body = root.m_171599_(
         "body",
         CubeListBuilder.m_171558_()
            .m_171514_(322, 0)
            .m_171481_(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .m_171514_(42, 493)
            .m_171481_(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(138, 493)
            .m_171488_(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(138, 493)
            .m_171488_(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(42, 493)
            .m_171481_(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .m_171514_(138, 493)
            .m_171488_(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(138, 493)
            .m_171488_(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .m_171514_(460, 493)
            .m_171481_(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(460, 493)
            .m_171481_(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(478, 493)
            .m_171481_(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(460, 493)
            .m_171481_(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(460, 493)
            .m_171481_(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .m_171514_(478, 493)
            .m_171481_(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .m_171514_(0, 169)
            .m_171481_(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 0)
            .m_171481_(11.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .m_171514_(356, 331)
            .m_171481_(11.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .m_171514_(196, 493)
            .m_171481_(11.0F, -34.0F, -80.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(0, 493)
            .m_171481_(11.0F, -34.0F, 60.0F, 1.0F, 14.0F, 20.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, 24.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, 6.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, -12.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, -30.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(11.0F, -34.0F, -48.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(678, 331)
            .m_171481_(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(0, 0)
            .m_171481_(-12.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .m_171514_(356, 331)
            .m_171481_(-12.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .m_171514_(196, 493)
            .m_171481_(-12.0F, -34.0F, -80.0F, 1.0F, 14.0F, 18.0F)
            .m_171514_(0, 493)
            .m_171481_(-12.0F, -34.0F, 60.0F, 1.0F, 14.0F, 20.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, 24.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, 6.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, -12.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, -30.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(350, 493)
            .m_171481_(-12.0F, -34.0F, -48.0F, 1.0F, 14.0F, 4.0F)
            .m_171514_(678, 331)
            .m_171481_(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .m_171514_(264, 493)
            .m_171481_(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(310, 493)
            .m_171481_(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(264, 493)
            .m_171481_(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .m_171514_(310, 493)
            .m_171481_(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .m_171514_(368, 169)
            .m_171481_(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .m_171514_(0, 331)
            .m_171481_(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .m_171514_(390, 493)
            .m_171481_(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(390, 493)
            .m_171481_(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .m_171514_(346, 493)
            .m_171481_(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(346, 493)
            .m_171481_(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(434, 493)
            .m_171488_(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(346, 493)
            .m_171481_(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(346, 493)
            .m_171481_(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(434, 493)
            .m_171488_(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(346, 493)
            .m_171481_(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(346, 493)
            .m_171481_(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(346, 493)
            .m_171481_(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(346, 493)
            .m_171481_(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(434, 493)
            .m_171488_(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(4.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(3.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(3.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(3.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(8.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(7.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(7.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(7.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-6.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-7.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-7.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-7.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .m_171514_(448, 493)
            .m_171481_(-10.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .m_171514_(414, 493)
            .m_171481_(-11.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .m_171514_(380, 493)
            .m_171481_(-11.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .m_171514_(488, 493)
            .m_171481_(-11.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.m_171599_(
         "w0", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.m_171599_(
         "w0_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.m_171599_(
         "w0_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.m_171599_(
         "w1", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.m_171599_(
         "w1_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.m_171599_(
         "w1_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.m_171599_(
         "w2", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.m_171599_(
         "w2_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.m_171599_(
         "w2_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.m_171599_(
         "w3", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.m_171599_(
         "w3_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.m_171599_(
         "w3_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.m_171599_(
         "w4", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.m_171599_(
         "w4_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.m_171599_(
         "w4_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.m_171599_(
         "w5", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.m_171599_(
         "w5_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.m_171599_(
         "w5_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.m_171599_(
         "w6", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.m_171599_(
         "w6_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.m_171599_(
         "w6_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.m_171599_(
         "w7", CubeListBuilder.m_171558_().m_171514_(470, 493).m_171481_(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.m_171419_(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.m_171599_(
         "w7_t0", CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.m_171419_(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.m_171599_(
         "w7_t1",
         CubeListBuilder.m_171558_().m_171514_(360, 493).m_171481_(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.m_171423_(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.m_171599_(
         "glass",
         CubeListBuilder.m_171558_()
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, 46.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, 28.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, 10.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, -8.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, -26.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, -44.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(11.0F, -34.0F, -62.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, 46.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, 28.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, 10.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, -8.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, -26.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, -44.0F, 1.0F, 14.0F, 14.0F)
            .m_171514_(234, 493)
            .m_171481_(-12.0F, -34.0F, -62.0F, 1.0F, 14.0F, 14.0F),
         PartPose.m_171419_(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.m_171565_(mesh, 1024, 1024);
   }

   public void pose(float wheelAngle) {
      for (int i = 0; i < this.wheels.size(); i++) {
         this.wheels.get(i).f_104203_ = wheelAngle * (this.ratio != null && i < this.ratio.length ? this.ratio[i] : 1.0F);
      }
   }

   public void showGlass(boolean glassPass) {
      this.body.f_104207_ = !glassPass;
      this.glass.f_104207_ = glassPass;
   }

   public void m_6973_(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void m_7695_(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.m_104306_(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }

   static {
      RATIOS.put("freight_loco", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("coal_wagon", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("food_wagon", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("mineral_wagon", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("steam_classic", new float[]{0.5714F, 0.5714F, 0.5714F, 0.5714F, 0.5714F, 0.5714F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("steam_modern", new float[]{0.5714F, 0.5714F, 0.5714F, 0.5714F, 0.5714F, 0.5714F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("coach_low", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("coach_mid", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("coach_high", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("metro_head", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
      RATIOS.put("metro_car", new float[]{1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F});
   }
}
