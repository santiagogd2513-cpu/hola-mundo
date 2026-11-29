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
      this.body = root.getChild("body");
      this.glass = root.getChild("glass");
      this.ratio = RATIOS.get(id);

      for (int i = 0; this.body.hasChild("w" + i); i++) {
         this.wheels.add(this.body.getChild("w" + i));
      }
   }

   private static LayerDefinition createFreightLocoLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(470, 321)
            .addBox(-9.0F, -7.0F, 29.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(566, 321)
            .addBox(3.0F, -7.0F, 30.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(566, 321)
            .addBox(-4.0F, -7.0F, 30.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(470, 321)
            .addBox(-9.0F, -7.0F, -59.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(566, 321)
            .addBox(3.0F, -7.0F, -58.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(566, 321)
            .addBox(-4.0F, -7.0F, -58.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(310, 377)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(310, 377)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(406, 377)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(310, 377)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(310, 377)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(406, 377)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(0, 321)
            .addBox(-8.0F, -6.0F, -26.0F, 16.0F, 4.0F, 52.0F)
            .texOffs(360, 0)
            .addBox(-12.0F, -12.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(136, 321)
            .addBox(11.0F, -22.0F, 48.0F, 1.0F, 10.0F, 32.0F)
            .texOffs(404, 321)
            .addBox(11.0F, -36.0F, 48.0F, 1.0F, 3.0F, 32.0F)
            .texOffs(978, 321)
            .addBox(11.0F, -33.0F, 74.0F, 1.0F, 11.0F, 6.0F)
            .texOffs(978, 321)
            .addBox(11.0F, -33.0F, 48.0F, 1.0F, 11.0F, 6.0F)
            .texOffs(0, 163)
            .addBox(12.0F, -19.0F, -74.0F, 1.0F, 4.0F, 154.0F)
            .texOffs(136, 321)
            .addBox(-12.0F, -22.0F, 48.0F, 1.0F, 10.0F, 32.0F)
            .texOffs(404, 321)
            .addBox(-12.0F, -36.0F, 48.0F, 1.0F, 3.0F, 32.0F)
            .texOffs(978, 321)
            .addBox(-12.0F, -33.0F, 74.0F, 1.0F, 11.0F, 6.0F)
            .texOffs(978, 321)
            .addBox(-12.0F, -33.0F, 48.0F, 1.0F, 11.0F, 6.0F)
            .texOffs(0, 163)
            .addBox(-13.0F, -19.0F, -74.0F, 1.0F, 4.0F, 154.0F)
            .texOffs(770, 321)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 24.0F, 1.0F)
            .texOffs(138, 377)
            .addBox(-11.0F, -22.0F, 48.0F, 22.0F, 10.0F, 1.0F)
            .texOffs(444, 377)
            .addBox(-11.0F, -36.0F, 48.0F, 22.0F, 2.0F, 1.0F)
            .texOffs(202, 321)
            .addBox(-13.0F, -38.0F, 46.0F, 26.0F, 2.0F, 36.0F)
            .texOffs(326, 321)
            .addBox(10.0F, -39.0F, 46.0F, 3.0F, 1.0F, 36.0F)
            .texOffs(326, 321)
            .addBox(-13.0F, -39.0F, 46.0F, 3.0F, 1.0F, 36.0F)
            .texOffs(930, 321)
            .addBox(-5.0F, -41.0F, 56.0F, 10.0F, 3.0F, 14.0F)
            .texOffs(624, 321)
            .addBox(-11.0F, -13.0F, 49.0F, 22.0F, 1.0F, 30.0F)
            .texOffs(70, 377)
            .addBox(-9.0F, -21.0F, 50.0F, 18.0F, 8.0F, 4.0F)
            .texOffs(332, 377)
            .addBox(-9.0F, -22.0F, 50.0F, 18.0F, 1.0F, 4.0F)
            .texOffs(376, 377)
            .addBox(-2.0F, -23.0F, 50.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(436, 377)
            .addBox(-1.0F, -25.0F, 51.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(490, 377)
            .addBox(-8.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(490, 377)
            .addBox(-5.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(490, 377)
            .addBox(4.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(490, 377)
            .addBox(7.0F, -24.0F, 52.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(392, 377)
            .addBox(5.0F, -23.0F, 50.0F, 3.0F, 1.0F, 4.0F)
            .texOffs(328, 377)
            .addBox(6.0F, -28.0F, 52.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(392, 377)
            .addBox(-8.0F, -23.0F, 50.0F, 3.0F, 1.0F, 4.0F)
            .texOffs(328, 377)
            .addBox(-7.0F, -28.0F, 52.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(0, 377)
            .addBox(3.0F, -22.0F, 62.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(282, 377)
            .addBox(3.0F, -30.0F, 68.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(0, 377)
            .addBox(-9.0F, -22.0F, 62.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(282, 377)
            .addBox(-9.0F, -30.0F, 68.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(254, 377)
            .addBox(-3.0F, -36.0F, 58.0F, 6.0F, 1.0F, 8.0F)
            .texOffs(892, 321)
            .addBox(-9.0F, -30.0F, 78.0F, 18.0F, 17.0F, 1.0F)
            .texOffs(310, 163)
            .addBox(-10.0F, -22.0F, -60.0F, 20.0F, 10.0F, 108.0F)
            .texOffs(778, 163)
            .addBox(-8.0F, -24.0F, -52.0F, 16.0F, 2.0F, 92.0F)
            .texOffs(816, 321)
            .addBox(-11.0F, -22.0F, -74.0F, 22.0F, 10.0F, 14.0F)
            .texOffs(188, 377)
            .addBox(-8.0F, -22.0F, -75.0F, 16.0F, 8.0F, 1.0F)
            .texOffs(416, 377)
            .addBox(7.0F, -24.0F, -76.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(416, 377)
            .addBox(-10.0F, -24.0F, -76.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(426, 377)
            .addBox(6.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(426, 377)
            .addBox(-9.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(114, 377)
            .addBox(-3.0F, -30.0F, -6.0F, 6.0F, 6.0F, 6.0F)
            .texOffs(222, 377)
            .addBox(-4.0F, -31.0F, -7.0F, 8.0F, 1.0F, 8.0F)
            .texOffs(114, 377)
            .addBox(-3.0F, -30.0F, -30.0F, 6.0F, 6.0F, 6.0F)
            .texOffs(222, 377)
            .addBox(-4.0F, -31.0F, -31.0F, 8.0F, 1.0F, 8.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, 43.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, 27.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, 11.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, -5.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, -21.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, -37.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(11.0F, -21.0F, -53.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(566, 163)
            .addBox(11.0F, -22.0F, -61.0F, 1.0F, 1.0F, 105.0F)
            .texOffs(888, 321)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(888, 321)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(296, 377)
            .addBox(13.0F, -16.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(296, 377)
            .addBox(13.0F, -21.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(296, 377)
            .addBox(13.0F, -26.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, 43.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, 27.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, 11.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, -5.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, -21.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, -37.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(184, 377)
            .addBox(-12.0F, -21.0F, -53.0F, 1.0F, 9.0F, 1.0F)
            .texOffs(566, 163)
            .addBox(-12.0F, -22.0F, -61.0F, 1.0F, 1.0F, 105.0F)
            .texOffs(888, 321)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(888, 321)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(296, 377)
            .addBox(-14.0F, -16.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(296, 377)
            .addBox(-14.0F, -21.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(296, 377)
            .addBox(-14.0F, -26.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(320, 377).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 54.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(320, 377).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 54.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(320, 377).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 34.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(320, 377).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 34.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(320, 377).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -34.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(320, 377).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -34.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(320, 377).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -54.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(320, 377).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -54.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(992, 321).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(728, 321)
            .addBox(11.0F, -33.0F, 54.0F, 1.0F, 11.0F, 20.0F)
            .texOffs(728, 321)
            .addBox(-12.0F, -33.0F, 54.0F, 1.0F, 11.0F, 20.0F)
            .texOffs(24, 377)
            .addBox(-11.0F, -34.0F, 48.0F, 22.0F, 12.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createCoalWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(226, 0)
            .addBox(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .texOffs(378, 128)
            .addBox(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(474, 128)
            .addBox(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(474, 128)
            .addBox(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(378, 128)
            .addBox(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(474, 128)
            .addBox(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(474, 128)
            .addBox(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(624, 128)
            .addBox(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(624, 128)
            .addBox(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(642, 128)
            .addBox(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(624, 128)
            .addBox(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(624, 128)
            .addBox(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(642, 128)
            .addBox(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(490, 0)
            .addBox(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -27.0F, -56.0F, 1.0F, 16.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(10.0F, -28.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, 47.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, 33.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, 19.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, 5.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, -9.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, -23.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, -37.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(12.0F, -27.0F, -51.0F, 1.0F, 16.0F, 3.0F)
            .texOffs(0, 128)
            .addBox(12.0F, -23.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -27.0F, -56.0F, 1.0F, 16.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(-12.0F, -28.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, 47.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, 33.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, 19.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, 5.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, -9.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, -23.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, -37.0F, 1.0F, 16.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(532, 128)
            .addBox(-13.0F, -27.0F, -51.0F, 1.0F, 16.0F, 3.0F)
            .texOffs(0, 128)
            .addBox(-13.0F, -23.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .texOffs(540, 128)
            .addBox(-11.0F, -27.0F, -56.0F, 22.0F, 16.0F, 1.0F)
            .texOffs(652, 128)
            .addBox(-12.0F, -28.0F, -57.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(540, 128)
            .addBox(-11.0F, -27.0F, 55.0F, 22.0F, 16.0F, 1.0F)
            .texOffs(652, 128)
            .addBox(-12.0F, -28.0F, 55.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(194, 128)
            .addBox(8.0F, -11.0F, -44.0F, 4.0F, 4.0F, 88.0F, new CubeDeformation(0.05F))
            .texOffs(194, 128)
            .addBox(-12.0F, -11.0F, -44.0F, 4.0F, 4.0F, 88.0F, new CubeDeformation(0.05F))
            .texOffs(586, 128)
            .addBox(13.0F, -27.0F, 51.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(586, 128)
            .addBox(13.0F, -27.0F, 46.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(610, 128)
            .addBox(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(13.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(586, 128)
            .addBox(13.0F, -27.0F, -47.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(586, 128)
            .addBox(13.0F, -27.0F, -52.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(610, 128)
            .addBox(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(13.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(586, 128)
            .addBox(-14.0F, -27.0F, 51.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(586, 128)
            .addBox(-14.0F, -27.0F, 46.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(610, 128)
            .addBox(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(-14.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(586, 128)
            .addBox(-14.0F, -27.0F, -47.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(586, 128)
            .addBox(-14.0F, -27.0F, -52.0F, 1.0F, 16.0F, 1.0F)
            .texOffs(610, 128)
            .addBox(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(610, 128)
            .addBox(-14.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(634, 128).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(634, 128).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(634, 128).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(634, 128).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(634, 128).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(634, 128).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(634, 128).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(634, 128).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(590, 128).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild("glass", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createFoodWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .texOffs(0, 115)
            .addBox(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(96, 115)
            .addBox(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(96, 115)
            .addBox(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(0, 115)
            .addBox(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(96, 115)
            .addBox(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(96, 115)
            .addBox(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(244, 115)
            .addBox(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(244, 115)
            .addBox(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(262, 115)
            .addBox(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(244, 115)
            .addBox(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(244, 115)
            .addBox(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(262, 115)
            .addBox(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(490, 0)
            .addBox(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .texOffs(264, 0)
            .addBox(11.0F, -14.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .texOffs(264, 0)
            .addBox(11.0F, -18.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(11.0F, -21.0F, -56.0F, 1.0F, 2.0F, 112.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, 54.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, 40.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, 26.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, 12.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, -2.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, -16.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, -30.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(12.0F, -22.0F, -44.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(264, 0)
            .addBox(-12.0F, -14.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .texOffs(264, 0)
            .addBox(-12.0F, -18.0F, -56.0F, 1.0F, 3.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(-12.0F, -21.0F, -56.0F, 1.0F, 2.0F, 112.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, 54.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, 40.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, 26.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, 12.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, -2.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, -16.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, -30.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(220, 115)
            .addBox(-13.0F, -22.0F, -44.0F, 1.0F, 11.0F, 2.0F)
            .texOffs(154, 115)
            .addBox(-11.0F, -29.0F, -56.0F, 22.0F, 18.0F, 1.0F)
            .texOffs(272, 115)
            .addBox(-12.0F, -30.0F, -57.0F, 24.0F, 1.0F, 2.0F)
            .texOffs(154, 115)
            .addBox(-11.0F, -29.0F, 55.0F, 22.0F, 18.0F, 1.0F)
            .texOffs(272, 115)
            .addBox(-12.0F, -30.0F, 55.0F, 24.0F, 1.0F, 2.0F)
            .texOffs(226, 115)
            .addBox(13.0F, -21.0F, 51.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(226, 115)
            .addBox(13.0F, -21.0F, 46.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(230, 115)
            .addBox(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(230, 115)
            .addBox(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(226, 115)
            .addBox(13.0F, -21.0F, -47.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(226, 115)
            .addBox(13.0F, -21.0F, -52.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(230, 115)
            .addBox(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(230, 115)
            .addBox(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(226, 115)
            .addBox(-14.0F, -21.0F, 51.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(226, 115)
            .addBox(-14.0F, -21.0F, 46.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(230, 115)
            .addBox(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(230, 115)
            .addBox(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(226, 115)
            .addBox(-14.0F, -21.0F, -47.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(226, 115)
            .addBox(-14.0F, -21.0F, -52.0F, 1.0F, 10.0F, 1.0F)
            .texOffs(230, 115)
            .addBox(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(230, 115)
            .addBox(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(254, 115).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(254, 115).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(254, 115).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(254, 115).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(254, 115).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(254, 115).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(254, 115).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(254, 115).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(200, 115).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild("glass", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createMineralWagonLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(226, 0)
            .addBox(-10.0F, -9.0F, -56.0F, 20.0F, 3.0F, 112.0F)
            .texOffs(194, 132)
            .addBox(-9.0F, -7.0F, 21.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(290, 132)
            .addBox(3.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(290, 132)
            .addBox(-4.0F, -7.0F, 22.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(194, 132)
            .addBox(-9.0F, -7.0F, -51.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(290, 132)
            .addBox(3.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(290, 132)
            .addBox(-4.0F, -7.0F, -50.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(446, 132)
            .addBox(-7.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(446, 132)
            .addBox(5.0F, -10.0F, 56.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(464, 132)
            .addBox(-1.0F, -9.0F, 57.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(446, 132)
            .addBox(-7.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(446, 132)
            .addBox(5.0F, -10.0F, -59.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(464, 132)
            .addBox(-1.0F, -9.0F, -60.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(490, 0)
            .addBox(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 112.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -31.0F, -56.0F, 1.0F, 20.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(10.0F, -32.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, 47.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, 33.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, 19.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, 5.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, -9.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, -23.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, -37.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(12.0F, -31.0F, -51.0F, 1.0F, 20.0F, 3.0F)
            .texOffs(0, 132)
            .addBox(12.0F, -25.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -31.0F, -56.0F, 1.0F, 20.0F, 112.0F)
            .texOffs(762, 0)
            .addBox(-12.0F, -32.0F, -56.0F, 2.0F, 1.0F, 112.0F)
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, 47.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, 33.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, 19.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, 5.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, -9.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, -23.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, -37.0F, 1.0F, 20.0F, 3.0F, new CubeDeformation(0.05F))
            .texOffs(348, 132)
            .addBox(-13.0F, -31.0F, -51.0F, 1.0F, 20.0F, 3.0F)
            .texOffs(0, 132)
            .addBox(-13.0F, -25.0F, -48.0F, 1.0F, 4.0F, 96.0F)
            .texOffs(362, 132)
            .addBox(-11.0F, -31.0F, -56.0F, 22.0F, 20.0F, 1.0F)
            .texOffs(474, 132)
            .addBox(-12.0F, -32.0F, -57.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(362, 132)
            .addBox(-11.0F, -31.0F, 55.0F, 22.0F, 20.0F, 1.0F)
            .texOffs(474, 132)
            .addBox(-12.0F, -32.0F, 55.0F, 24.0F, 1.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(11.0F, -31.0F, 26.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(-12.0F, -31.0F, 26.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(11.0F, -31.0F, -2.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(-12.0F, -31.0F, -2.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(11.0F, -31.0F, -30.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(356, 132)
            .addBox(-12.0F, -31.0F, -30.0F, 1.0F, 20.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(408, 132)
            .addBox(13.0F, -31.0F, 51.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(408, 132)
            .addBox(13.0F, -31.0F, 46.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(432, 132)
            .addBox(13.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -30.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(408, 132)
            .addBox(13.0F, -31.0F, -47.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(408, 132)
            .addBox(13.0F, -31.0F, -52.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(432, 132)
            .addBox(13.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(13.0F, -30.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(408, 132)
            .addBox(-14.0F, -31.0F, 51.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(408, 132)
            .addBox(-14.0F, -31.0F, 46.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(432, 132)
            .addBox(-14.0F, -15.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -20.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -25.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -30.0F, 46.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(408, 132)
            .addBox(-14.0F, -31.0F, -47.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(408, 132)
            .addBox(-14.0F, -31.0F, -52.0F, 1.0F, 20.0F, 1.0F)
            .texOffs(432, 132)
            .addBox(-14.0F, -15.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -20.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -25.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(432, 132)
            .addBox(-14.0F, -30.0F, -52.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(456, 132).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(456, 132).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(456, 132).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(456, 132).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(456, 132).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(456, 132).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -26.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(456, 132).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(456, 132).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(412, 132).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild("glass", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createSteamClassicLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-10.0F, -11.0F, -86.0F, 20.0F, 3.0F, 130.0F)
            .texOffs(540, 133)
            .addBox(-10.0F, -9.0F, 46.0F, 20.0F, 3.0F, 42.0F)
            .texOffs(78, 195)
            .addBox(7.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .texOffs(152, 195)
            .addBox(8.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .texOffs(434, 195)
            .addBox(11.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .texOffs(78, 195)
            .addBox(-8.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .texOffs(152, 195)
            .addBox(-9.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .texOffs(434, 195)
            .addBox(-14.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .texOffs(414, 0)
            .addBox(-12.0F, -12.0F, -20.0F, 24.0F, 2.0F, 64.0F, new CubeDeformation(0.05F))
            .texOffs(300, 0)
            .addBox(11.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .texOffs(0, 133)
            .addBox(11.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .texOffs(344, 195)
            .addBox(11.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(344, 195)
            .addBox(11.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(114, 133)
            .addBox(12.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F)
            .texOffs(300, 0)
            .addBox(-12.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .texOffs(0, 133)
            .addBox(-12.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .texOffs(344, 195)
            .addBox(-12.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(344, 195)
            .addBox(-12.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(114, 133)
            .addBox(-13.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F)
            .texOffs(590, 0)
            .addBox(-13.0F, -46.0F, -22.0F, 26.0F, 2.0F, 62.0F)
            .texOffs(766, 0)
            .addBox(10.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .texOffs(766, 0)
            .addBox(-13.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .texOffs(314, 133)
            .addBox(-11.0F, -13.0F, -19.0F, 22.0F, 1.0F, 54.0F)
            .texOffs(366, 195)
            .addBox(-8.0F, -28.0F, -19.0F, 16.0F, 15.0F, 6.0F)
            .texOffs(752, 195)
            .addBox(-2.0F, -31.0F, -18.0F, 4.0F, 3.0F, 4.0F)
            .texOffs(840, 195)
            .addBox(-2.0F, -24.0F, -13.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(890, 195)
            .addBox(-1.0F, -23.0F, -11.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(882, 195)
            .addBox(-7.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(882, 195)
            .addBox(4.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(746, 195)
            .addBox(5.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(746, 195)
            .addBox(-6.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(604, 195)
            .addBox(3.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(732, 195)
            .addBox(3.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(604, 195)
            .addBox(-9.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(732, 195)
            .addBox(-9.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(862, 195)
            .addBox(6.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(862, 195)
            .addBox(-9.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(410, 195)
            .addBox(-3.0F, -47.0F, -76.0F, 6.0F, 14.0F, 6.0F)
            .texOffs(680, 195)
            .addBox(-4.0F, -49.0F, -77.0F, 8.0F, 2.0F, 8.0F)
            .texOffs(468, 195)
            .addBox(-4.0F, -43.0F, -44.0F, 8.0F, 10.0F, 8.0F)
            .texOffs(628, 195)
            .addBox(-3.0F, -40.0F, -58.0F, 6.0F, 7.0F, 6.0F)
            .texOffs(712, 195)
            .addBox(-3.0F, -40.0F, -82.0F, 6.0F, 5.0F, 4.0F)
            .texOffs(550, 195)
            .addBox(-8.0F, -30.0F, -85.0F, 16.0F, 15.0F, 1.0F)
            .texOffs(228, 133)
            .addBox(11.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .texOffs(796, 133)
            .addBox(10.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .texOffs(884, 133)
            .addBox(12.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .texOffs(228, 133)
            .addBox(-12.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .texOffs(796, 133)
            .addBox(-12.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .texOffs(884, 133)
            .addBox(-13.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .texOffs(664, 133)
            .addBox(-12.0F, -11.0F, 46.0F, 24.0F, 2.0F, 42.0F)
            .texOffs(254, 195)
            .addBox(-11.0F, -34.0F, 46.0F, 22.0F, 23.0F, 1.0F)
            .texOffs(504, 195)
            .addBox(-11.0F, -26.0F, 87.0F, 22.0F, 15.0F, 1.0F)
            .texOffs(652, 195)
            .addBox(-2.0F, -11.0F, 36.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.05F))
            .texOffs(500, 195)
            .addBox(12.0F, -28.0F, 49.0F, 1.0F, 16.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(464, 195)
            .addBox(13.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(464, 195)
            .addBox(13.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(768, 195)
            .addBox(13.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(768, 195)
            .addBox(13.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(768, 195)
            .addBox(13.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(464, 195)
            .addBox(-14.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(464, 195)
            .addBox(-14.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(768, 195)
            .addBox(-14.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(768, 195)
            .addBox(-14.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(768, 195)
            .addBox(-14.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(852, 195)
            .addBox(-7.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(852, 195)
            .addBox(5.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(872, 195)
            .addBox(-1.0F, -9.0F, 88.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(852, 195)
            .addBox(-7.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(852, 195)
            .addBox(5.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(872, 195)
            .addBox(-1.0F, -9.0F, -89.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(782, 195)
            .addBox(-10.0F, -8.0F, -91.0F, 20.0F, 3.0F, 3.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t2 = p_w0.addOrReplaceChild(
         "w0_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t2 = p_w1.addOrReplaceChild(
         "w1_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t2 = p_w2.addOrReplaceChild(
         "w2_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t2 = p_w3.addOrReplaceChild(
         "w3_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t2 = p_w4.addOrReplaceChild(
         "w4_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t2 = p_w5.addOrReplaceChild(
         "w5_t2",
         CubeListBuilder.create().texOffs(222, 195).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w8 = p_body.addOrReplaceChild(
         "w8", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w8_t0 = p_w8.addOrReplaceChild(
         "w8_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w8_t1 = p_w8.addOrReplaceChild(
         "w8_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w9 = p_body.addOrReplaceChild(
         "w9", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w9_t0 = p_w9.addOrReplaceChild(
         "w9_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w9_t1 = p_w9.addOrReplaceChild(
         "w9_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w10 = p_body.addOrReplaceChild(
         "w10", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w10_t0 = p_w10.addOrReplaceChild(
         "w10_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w10_t1 = p_w10.addOrReplaceChild(
         "w10_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w11 = p_body.addOrReplaceChild(
         "w11", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w11_t0 = p_w11.addOrReplaceChild(
         "w11_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w11_t1 = p_w11.addOrReplaceChild(
         "w11_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w12 = p_body.addOrReplaceChild(
         "w12", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w12_t0 = p_w12.addOrReplaceChild(
         "w12_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w12_t1 = p_w12.addOrReplaceChild(
         "w12_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w13 = p_body.addOrReplaceChild(
         "w13", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w13_t0 = p_w13.addOrReplaceChild(
         "w13_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w13_t1 = p_w13.addOrReplaceChild(
         "w13_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w14 = p_body.addOrReplaceChild(
         "w14", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w14_t0 = p_w14.addOrReplaceChild(
         "w14_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w14_t1 = p_w14.addOrReplaceChild(
         "w14_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w15 = p_body.addOrReplaceChild(
         "w15", CubeListBuilder.create().texOffs(828, 195).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w15_t0 = p_w15.addOrReplaceChild(
         "w15_t0", CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w15_t1 = p_w15.addOrReplaceChild(
         "w15_t1",
         CubeListBuilder.create().texOffs(584, 195).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_boiler_r0 = p_body.addOrReplaceChild(
         "boiler_r0",
         CubeListBuilder.create().texOffs(896, 0).addBox(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.offset(0.0F, -22.0F, -42.0F)
      );
      PartDefinition p_boiler_r1 = p_body.addOrReplaceChild(
         "boiler_r1",
         CubeListBuilder.create().texOffs(896, 0).addBox(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -42.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_boiler_r2 = p_body.addOrReplaceChild(
         "boiler_r2",
         CubeListBuilder.create().texOffs(896, 0).addBox(-9.0F, -9.0F, -22.0F, 18.0F, 18.0F, 44.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -42.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_smokebox_r0 = p_body.addOrReplaceChild(
         "smokebox_r0",
         CubeListBuilder.create().texOffs(0, 195).addBox(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.offset(0.0F, -22.0F, -74.0F)
      );
      PartDefinition p_smokebox_r1 = p_body.addOrReplaceChild(
         "smokebox_r1",
         CubeListBuilder.create().texOffs(0, 195).addBox(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -74.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_smokebox_r2 = p_body.addOrReplaceChild(
         "smokebox_r2",
         CubeListBuilder.create().texOffs(0, 195).addBox(-9.5F, -9.5F, -10.0F, 19.0F, 19.0F, 20.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -74.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band28_r0 = p_body.addOrReplaceChild(
         "band28_r0",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offset(0.0F, -22.0F, -28.0F)
      );
      PartDefinition p_band28_r1 = p_body.addOrReplaceChild(
         "band28_r1",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -28.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band28_r2 = p_body.addOrReplaceChild(
         "band28_r2",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -28.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band44_r0 = p_body.addOrReplaceChild(
         "band44_r0",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offset(0.0F, -22.0F, -44.0F)
      );
      PartDefinition p_band44_r1 = p_body.addOrReplaceChild(
         "band44_r1",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -44.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band44_r2 = p_body.addOrReplaceChild(
         "band44_r2",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -44.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_band58_r0 = p_body.addOrReplaceChild(
         "band58_r0",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offset(0.0F, -22.0F, -58.0F)
      );
      PartDefinition p_band58_r1 = p_body.addOrReplaceChild(
         "band58_r1",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -58.0F, 0.0F, 0.0F, 0.524F)
      );
      PartDefinition p_band58_r2 = p_body.addOrReplaceChild(
         "band58_r2",
         CubeListBuilder.create().texOffs(300, 195).addBox(-10.0F, -10.0F, -1.0F, 20.0F, 20.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -22.0F, -58.0F, 0.0F, 0.0F, 1.047F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(466, 133)
            .addBox(11.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F)
            .texOffs(466, 133)
            .addBox(-12.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createSteamModernLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-10.0F, -11.0F, -86.0F, 20.0F, 3.0F, 130.0F)
            .texOffs(202, 199)
            .addBox(-10.0F, -9.0F, 46.0F, 20.0F, 3.0F, 42.0F)
            .texOffs(624, 199)
            .addBox(7.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .texOffs(698, 199)
            .addBox(8.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .texOffs(960, 199)
            .addBox(11.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .texOffs(624, 199)
            .addBox(-8.0F, -8.0F, -44.0F, 1.0F, 2.0F, 36.0F)
            .texOffs(698, 199)
            .addBox(-9.0F, -8.0F, -60.0F, 1.0F, 2.0F, 34.0F)
            .texOffs(960, 199)
            .addBox(-14.0F, -12.0F, -68.0F, 3.0F, 7.0F, 12.0F)
            .texOffs(0, 133)
            .addBox(-12.0F, -12.0F, -20.0F, 24.0F, 2.0F, 64.0F, new CubeDeformation(0.05F))
            .texOffs(756, 0)
            .addBox(11.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .texOffs(482, 133)
            .addBox(11.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .texOffs(894, 199)
            .addBox(11.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(894, 199)
            .addBox(11.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(596, 133)
            .addBox(12.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F, new CubeDeformation(0.05F))
            .texOffs(756, 0)
            .addBox(-12.0F, -26.0F, -20.0F, 1.0F, 14.0F, 56.0F)
            .texOffs(482, 133)
            .addBox(-12.0F, -44.0F, -20.0F, 1.0F, 6.0F, 56.0F)
            .texOffs(894, 199)
            .addBox(-12.0F, -38.0F, 26.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(894, 199)
            .addBox(-12.0F, -38.0F, -20.0F, 1.0F, 12.0F, 10.0F)
            .texOffs(596, 133)
            .addBox(-13.0F, -22.0F, -20.0F, 1.0F, 4.0F, 56.0F, new CubeDeformation(0.05F))
            .texOffs(176, 133)
            .addBox(-13.0F, -46.0F, -22.0F, 26.0F, 2.0F, 62.0F)
            .texOffs(352, 133)
            .addBox(10.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .texOffs(352, 133)
            .addBox(-13.0F, -47.0F, -22.0F, 3.0F, 1.0F, 62.0F)
            .texOffs(796, 133)
            .addBox(-11.0F, -13.0F, -19.0F, 22.0F, 1.0F, 54.0F)
            .texOffs(916, 199)
            .addBox(-8.0F, -28.0F, -19.0F, 16.0F, 15.0F, 6.0F)
            .texOffs(226, 252)
            .addBox(-2.0F, -31.0F, -18.0F, 4.0F, 3.0F, 4.0F)
            .texOffs(330, 252)
            .addBox(-2.0F, -24.0F, -13.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(380, 252)
            .addBox(-1.0F, -23.0F, -11.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(372, 252)
            .addBox(-7.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(372, 252)
            .addBox(4.0F, -26.0F, -13.0F, 3.0F, 4.0F, 1.0F)
            .texOffs(220, 252)
            .addBox(5.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(220, 252)
            .addBox(-6.0F, -20.0F, -13.0F, 1.0F, 6.0F, 2.0F)
            .texOffs(106, 252)
            .addBox(3.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(206, 252)
            .addBox(3.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(106, 252)
            .addBox(-9.0F, -22.0F, 6.0F, 6.0F, 9.0F, 6.0F)
            .texOffs(206, 252)
            .addBox(-9.0F, -30.0F, 12.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(352, 252)
            .addBox(6.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(352, 252)
            .addBox(-9.0F, -17.0F, 88.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(604, 0)
            .addBox(-10.0F, -34.0F, -76.0F, 20.0F, 22.0F, 56.0F)
            .texOffs(0, 199)
            .addBox(-7.0F, -37.0F, -70.0F, 14.0F, 3.0F, 50.0F)
            .texOffs(800, 199)
            .addBox(-9.0F, -32.0F, -82.0F, 18.0F, 20.0F, 6.0F)
            .texOffs(0, 252)
            .addBox(-7.0F, -28.0F, -86.0F, 14.0F, 14.0F, 4.0F)
            .texOffs(186, 252)
            .addBox(-4.0F, -24.0F, -88.0F, 8.0F, 8.0F, 2.0F)
            .texOffs(300, 0)
            .addBox(10.0F, -24.0F, -76.0F, 3.0F, 10.0F, 72.0F)
            .texOffs(300, 0)
            .addBox(-13.0F, -24.0F, -76.0F, 3.0F, 10.0F, 72.0F)
            .texOffs(450, 0)
            .addBox(12.0F, -22.0F, -80.0F, 1.0F, 4.0F, 76.0F, new CubeDeformation(0.1F))
            .texOffs(450, 0)
            .addBox(-13.0F, -22.0F, -80.0F, 1.0F, 4.0F, 76.0F, new CubeDeformation(0.1F))
            .texOffs(158, 252)
            .addBox(-3.0F, -39.0F, -64.0F, 6.0F, 2.0F, 8.0F)
            .texOffs(302, 252)
            .addBox(-3.0F, -30.0F, -90.0F, 6.0F, 4.0F, 2.0F)
            .texOffs(710, 133)
            .addBox(11.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .texOffs(458, 199)
            .addBox(10.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .texOffs(546, 199)
            .addBox(12.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .texOffs(710, 133)
            .addBox(-12.0F, -28.0F, 46.0F, 1.0F, 17.0F, 42.0F)
            .texOffs(458, 199)
            .addBox(-12.0F, -29.0F, 46.0F, 2.0F, 1.0F, 42.0F, new CubeDeformation(0.05F))
            .texOffs(546, 199)
            .addBox(-13.0F, -20.0F, 48.0F, 1.0F, 4.0F, 38.0F)
            .texOffs(326, 199)
            .addBox(-12.0F, -11.0F, 46.0F, 24.0F, 2.0F, 42.0F)
            .texOffs(848, 199)
            .addBox(-11.0F, -34.0F, 46.0F, 22.0F, 23.0F, 1.0F)
            .texOffs(40, 252)
            .addBox(-11.0F, -26.0F, 87.0F, 22.0F, 15.0F, 1.0F)
            .texOffs(130, 252)
            .addBox(-2.0F, -11.0F, 36.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.05F))
            .texOffs(36, 252)
            .addBox(12.0F, -28.0F, 49.0F, 1.0F, 16.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(990, 199)
            .addBox(13.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(990, 199)
            .addBox(13.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(242, 252)
            .addBox(13.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(242, 252)
            .addBox(13.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(242, 252)
            .addBox(13.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(990, 199)
            .addBox(-14.0F, -30.0F, 33.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(990, 199)
            .addBox(-14.0F, -30.0F, 28.0F, 1.0F, 18.0F, 1.0F)
            .texOffs(242, 252)
            .addBox(-14.0F, -16.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(242, 252)
            .addBox(-14.0F, -21.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(242, 252)
            .addBox(-14.0F, -26.0F, 28.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(342, 252)
            .addBox(-7.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(342, 252)
            .addBox(5.0F, -10.0F, 88.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(362, 252)
            .addBox(-1.0F, -9.0F, 88.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(342, 252)
            .addBox(-7.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(342, 252)
            .addBox(5.0F, -10.0F, -89.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(362, 252)
            .addBox(-1.0F, -9.0F, -89.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(256, 252)
            .addBox(-10.0F, -8.0F, -91.0F, 20.0F, 3.0F, 3.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t2 = p_w0.addOrReplaceChild(
         "w0_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -8.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t2 = p_w1.addOrReplaceChild(
         "w1_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t2 = p_w2.addOrReplaceChild(
         "w2_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -26.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t2 = p_w3.addOrReplaceChild(
         "w3_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t2 = p_w4.addOrReplaceChild(
         "w4_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -7.0F, -44.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t2 = p_w5.addOrReplaceChild(
         "w5_t2",
         CubeListBuilder.create().texOffs(768, 199).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.047F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -76.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w8 = p_body.addOrReplaceChild(
         "w8", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w8_t0 = p_w8.addOrReplaceChild(
         "w8_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w8_t1 = p_w8.addOrReplaceChild(
         "w8_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w9 = p_body.addOrReplaceChild(
         "w9", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 52.0F)
      );
      PartDefinition p_w9_t0 = p_w9.addOrReplaceChild(
         "w9_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w9_t1 = p_w9.addOrReplaceChild(
         "w9_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w10 = p_body.addOrReplaceChild(
         "w10", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w10_t0 = p_w10.addOrReplaceChild(
         "w10_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w10_t1 = p_w10.addOrReplaceChild(
         "w10_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w11 = p_body.addOrReplaceChild(
         "w11", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 62.0F)
      );
      PartDefinition p_w11_t0 = p_w11.addOrReplaceChild(
         "w11_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w11_t1 = p_w11.addOrReplaceChild(
         "w11_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w12 = p_body.addOrReplaceChild(
         "w12", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w12_t0 = p_w12.addOrReplaceChild(
         "w12_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w12_t1 = p_w12.addOrReplaceChild(
         "w12_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w13 = p_body.addOrReplaceChild(
         "w13", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 72.0F)
      );
      PartDefinition p_w13_t0 = p_w13.addOrReplaceChild(
         "w13_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w13_t1 = p_w13.addOrReplaceChild(
         "w13_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w14 = p_body.addOrReplaceChild(
         "w14", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w14_t0 = p_w14.addOrReplaceChild(
         "w14_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w14_t1 = p_w14.addOrReplaceChild(
         "w14_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w15 = p_body.addOrReplaceChild(
         "w15", CubeListBuilder.create().texOffs(318, 252).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 82.0F)
      );
      PartDefinition p_w15_t0 = p_w15.addOrReplaceChild(
         "w15_t0", CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w15_t1 = p_w15.addOrReplaceChild(
         "w15_t1",
         CubeListBuilder.create().texOffs(86, 252).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(128, 199)
            .addBox(11.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F)
            .texOffs(128, 199)
            .addBox(-12.0F, -38.0F, -10.0F, 1.0F, 12.0F, 36.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 512);
   }

   private static LayerDefinition createCoachLowLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(644, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(670, 333)
            .addBox(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(766, 333)
            .addBox(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(766, 333)
            .addBox(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(670, 333)
            .addBox(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(766, 333)
            .addBox(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(766, 333)
            .addBox(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(80, 495)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(80, 495)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(98, 495)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(80, 495)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(80, 495)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(98, 495)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(0, 171)
            .addBox(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -22.0F, -80.0F, 1.0F, 11.0F, 160.0F)
            .texOffs(322, 0)
            .addBox(11.0F, -36.0F, -80.0F, 1.0F, 5.0F, 160.0F)
            .texOffs(824, 333)
            .addBox(11.0F, -31.0F, -80.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(824, 333)
            .addBox(11.0F, -31.0F, 62.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, 46.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, 30.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, 14.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, -2.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, -18.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, -34.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(11.0F, -31.0F, -50.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(356, 333)
            .addBox(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -22.0F, -80.0F, 1.0F, 11.0F, 160.0F)
            .texOffs(322, 0)
            .addBox(-12.0F, -36.0F, -80.0F, 1.0F, 5.0F, 160.0F)
            .texOffs(824, 333)
            .addBox(-12.0F, -31.0F, -80.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(824, 333)
            .addBox(-12.0F, -31.0F, 62.0F, 1.0F, 9.0F, 18.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, 46.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, 30.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, 14.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, -2.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, -18.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, -34.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(994, 333)
            .addBox(-12.0F, -31.0F, -50.0F, 1.0F, 9.0F, 4.0F)
            .texOffs(356, 333)
            .addBox(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(862, 333)
            .addBox(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(908, 333)
            .addBox(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(862, 333)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(908, 333)
            .addBox(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(368, 171)
            .addBox(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 333)
            .addBox(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .texOffs(0, 495)
            .addBox(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(0, 495)
            .addBox(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(970, 333)
            .addBox(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(970, 333)
            .addBox(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 495)
            .addBox(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(970, 333)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(970, 333)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 495)
            .addBox(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(970, 333)
            .addBox(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(970, 333)
            .addBox(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 495)
            .addBox(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(970, 333)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(970, 333)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 495)
            .addBox(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 495)
            .addBox(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, 43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, 42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, 48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, 27.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, 26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, 32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, 16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, -5.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, -6.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, 0.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, -16.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, -37.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, -38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, -32.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(4.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(3.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(3.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(8.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(7.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(7.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-6.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-7.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-7.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F)
            .texOffs(68, 495)
            .addBox(-10.0F, -13.0F, -53.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(24, 495)
            .addBox(-11.0F, -16.0F, -54.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(44, 495)
            .addBox(-11.0F, -24.0F, -48.0F, 4.0F, 8.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(90, 495).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(90, 495).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(90, 495).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(90, 495).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(90, 495).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(90, 495).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(90, 495).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(90, 495).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(974, 333).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, 50.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, 34.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, 18.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, 2.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, -14.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, -30.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, -46.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(11.0F, -31.0F, -62.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, 50.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, 34.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, 18.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, 2.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, -14.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, -30.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, -46.0F, 1.0F, 9.0F, 12.0F)
            .texOffs(944, 333)
            .addBox(-12.0F, -31.0F, -62.0F, 1.0F, 9.0F, 12.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 1024);
   }

   private static LayerDefinition createCoachMidLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(322, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(716, 332)
            .addBox(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(812, 332)
            .addBox(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(812, 332)
            .addBox(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(716, 332)
            .addBox(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(812, 332)
            .addBox(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(812, 332)
            .addBox(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(80, 494)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(80, 494)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(98, 494)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(80, 494)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(80, 494)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(98, 494)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(0, 170)
            .addBox(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -21.0F, -80.0F, 1.0F, 10.0F, 160.0F)
            .texOffs(682, 0)
            .addBox(11.0F, -36.0F, -80.0F, 1.0F, 3.0F, 160.0F)
            .texOffs(670, 332)
            .addBox(11.0F, -33.0F, -80.0F, 1.0F, 12.0F, 22.0F)
            .texOffs(670, 332)
            .addBox(11.0F, -33.0F, 58.0F, 1.0F, 12.0F, 22.0F)
            .texOffs(1010, 332)
            .addBox(11.0F, -33.0F, 38.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(11.0F, -33.0F, 18.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(11.0F, -33.0F, -2.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(11.0F, -33.0F, -22.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(11.0F, -33.0F, -42.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(356, 332)
            .addBox(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -21.0F, -80.0F, 1.0F, 10.0F, 160.0F)
            .texOffs(682, 0)
            .addBox(-12.0F, -36.0F, -80.0F, 1.0F, 3.0F, 160.0F)
            .texOffs(670, 332)
            .addBox(-12.0F, -33.0F, -80.0F, 1.0F, 12.0F, 22.0F)
            .texOffs(670, 332)
            .addBox(-12.0F, -33.0F, 58.0F, 1.0F, 12.0F, 22.0F)
            .texOffs(1010, 332)
            .addBox(-12.0F, -33.0F, 38.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(-12.0F, -33.0F, 18.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(-12.0F, -33.0F, -2.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(-12.0F, -33.0F, -22.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(1010, 332)
            .addBox(-12.0F, -33.0F, -42.0F, 1.0F, 12.0F, 4.0F)
            .texOffs(356, 332)
            .addBox(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(904, 332)
            .addBox(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(950, 332)
            .addBox(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(904, 332)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(950, 332)
            .addBox(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(368, 170)
            .addBox(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 332)
            .addBox(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .texOffs(10, 494)
            .addBox(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(10, 494)
            .addBox(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(986, 332)
            .addBox(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(986, 332)
            .addBox(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 494)
            .addBox(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(986, 332)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(986, 332)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 494)
            .addBox(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(986, 332)
            .addBox(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(986, 332)
            .addBox(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 494)
            .addBox(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(986, 332)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(986, 332)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(54, 494)
            .addBox(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(54, 494)
            .addBox(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(68, 494)
            .addBox(4.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(3.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(3.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(3.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(8.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(7.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(7.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(7.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-6.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-7.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-7.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-7.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-10.0F, -13.0F, 39.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-11.0F, -16.0F, 38.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-11.0F, -27.0F, 44.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-11.0F, -29.0F, 44.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(4.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(3.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(3.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(3.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(8.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(7.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(7.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(7.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-6.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-7.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-7.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-7.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-10.0F, -13.0F, 19.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-11.0F, -16.0F, 18.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-11.0F, -27.0F, 24.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-11.0F, -29.0F, 24.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(4.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(3.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(3.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(3.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(8.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(7.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(7.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(7.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-6.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-7.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-7.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-7.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-10.0F, -13.0F, -1.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-11.0F, -16.0F, -2.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-11.0F, -27.0F, 4.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-11.0F, -29.0F, 4.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(4.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(3.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(3.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(3.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(8.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(7.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(7.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-6.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-7.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-7.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-7.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-10.0F, -13.0F, -21.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-11.0F, -16.0F, -22.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-11.0F, -27.0F, -16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-11.0F, -29.0F, -16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(4.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(3.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(3.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(3.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(8.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(7.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(7.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(7.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-6.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-7.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-7.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-7.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(68, 494)
            .addBox(-10.0F, -13.0F, -41.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(34, 494)
            .addBox(-11.0F, -16.0F, -42.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(0, 494)
            .addBox(-11.0F, -27.0F, -36.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(108, 494)
            .addBox(-11.0F, -29.0F, -36.0F, 4.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(90, 494).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(90, 494).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(90, 494).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(90, 494).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(90, 494).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(90, 494).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(90, 494).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(90, 494).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(990, 332).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, 42.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, 22.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, 2.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, -18.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, -38.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(11.0F, -33.0F, -58.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, 42.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, 22.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, 2.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, -18.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, -38.0F, 1.0F, 12.0F, 16.0F)
            .texOffs(870, 332)
            .addBox(-12.0F, -33.0F, -58.0F, 1.0F, 12.0F, 16.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 1024);
   }

   private static LayerDefinition createCoachHighLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(322, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(314, 493)
            .addBox(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(410, 493)
            .addBox(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(410, 493)
            .addBox(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(314, 493)
            .addBox(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(410, 493)
            .addBox(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(410, 493)
            .addBox(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(814, 493)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(814, 493)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(832, 493)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(814, 493)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(814, 493)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(832, 493)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(0, 169)
            .addBox(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .texOffs(356, 331)
            .addBox(11.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .texOffs(506, 493)
            .addBox(11.0F, -34.0F, -80.0F, 1.0F, 14.0F, 16.0F)
            .texOffs(506, 493)
            .addBox(11.0F, -34.0F, 64.0F, 1.0F, 14.0F, 16.0F)
            .texOffs(626, 493)
            .addBox(11.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(11.0F, -34.0F, 20.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(11.0F, -34.0F, -2.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(11.0F, -34.0F, -24.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(11.0F, -34.0F, -46.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(678, 331)
            .addBox(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(0, 493)
            .addBox(12.0F, -36.0F, -78.0F, 1.0F, 1.0F, 156.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .texOffs(356, 331)
            .addBox(-12.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .texOffs(506, 493)
            .addBox(-12.0F, -34.0F, -80.0F, 1.0F, 14.0F, 16.0F)
            .texOffs(506, 493)
            .addBox(-12.0F, -34.0F, 64.0F, 1.0F, 14.0F, 16.0F)
            .texOffs(626, 493)
            .addBox(-12.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(-12.0F, -34.0F, 20.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(-12.0F, -34.0F, -2.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(-12.0F, -34.0F, -24.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(626, 493)
            .addBox(-12.0F, -34.0F, -46.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(678, 331)
            .addBox(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(0, 493)
            .addBox(-13.0F, -36.0F, -78.0F, 1.0F, 1.0F, 156.0F)
            .texOffs(540, 493)
            .addBox(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(586, 493)
            .addBox(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(540, 493)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(586, 493)
            .addBox(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(368, 169)
            .addBox(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 331)
            .addBox(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .texOffs(656, 493)
            .addBox(-5.0F, -42.0F, 36.0F, 10.0F, 2.0F, 12.0F)
            .texOffs(656, 493)
            .addBox(-5.0F, -42.0F, -8.0F, 10.0F, 2.0F, 12.0F)
            .texOffs(656, 493)
            .addBox(-5.0F, -42.0F, -52.0F, 10.0F, 2.0F, 12.0F)
            .texOffs(622, 493)
            .addBox(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(622, 493)
            .addBox(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(782, 493)
            .addBox(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(622, 493)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(622, 493)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(782, 493)
            .addBox(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(622, 493)
            .addBox(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(622, 493)
            .addBox(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(782, 493)
            .addBox(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(622, 493)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(622, 493)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(782, 493)
            .addBox(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(782, 493)
            .addBox(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, 47.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, 46.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, 52.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, 46.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, 47.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, 46.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, 52.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, 46.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, 38.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, 41.0F, 1.0F, 7.0F, 1.0F)
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, 25.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, 24.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, 30.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, 24.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, 25.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, 24.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, 30.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, 24.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, 16.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, 19.0F, 1.0F, 7.0F, 1.0F)
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, 3.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, 2.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, 8.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, 2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, 3.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, 2.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, 8.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, 2.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, -6.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, -3.0F, 1.0F, 7.0F, 1.0F)
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, -19.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, -20.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, -14.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, -20.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, -19.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, -20.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, -14.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, -20.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, -28.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, -25.0F, 1.0F, 7.0F, 1.0F)
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, -41.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, -42.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, -36.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, -42.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, -41.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, -42.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, -36.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, -42.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, -50.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, -47.0F, 1.0F, 7.0F, 1.0F)
            .texOffs(796, 493)
            .addBox(5.0F, -13.0F, -63.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(4.0F, -16.0F, -64.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(4.0F, -28.0F, -58.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(4.0F, -17.0F, -64.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(796, 493)
            .addBox(-10.0F, -13.0F, -63.0F, 5.0F, 2.0F, 4.0F)
            .texOffs(716, 493)
            .addBox(-11.0F, -16.0F, -64.0F, 7.0F, 3.0F, 6.0F)
            .texOffs(700, 493)
            .addBox(-11.0F, -28.0F, -58.0F, 7.0F, 12.0F, 1.0F)
            .texOffs(742, 493)
            .addBox(-5.0F, -17.0F, -64.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(760, 493)
            .addBox(6.0F, -19.0F, -72.0F, 5.0F, 1.0F, 6.0F)
            .texOffs(756, 493)
            .addBox(8.0F, -18.0F, -69.0F, 1.0F, 7.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(824, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(824, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(824, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(824, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(824, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(824, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(824, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(824, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(636, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, 46.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, 24.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, 2.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, -20.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, -42.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(11.0F, -34.0F, -64.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, 46.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, 24.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, 2.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, -20.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, -42.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(468, 493)
            .addBox(-12.0F, -34.0F, -64.0F, 1.0F, 14.0F, 18.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 1024);
   }

   private static LayerDefinition createMetroHeadLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(0, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(346, 297)
            .addBox(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(442, 297)
            .addBox(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(442, 297)
            .addBox(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(346, 297)
            .addBox(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(442, 297)
            .addBox(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(442, 297)
            .addBox(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(584, 419)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(584, 419)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(710, 419)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(584, 419)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(584, 419)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(710, 419)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(626, 0)
            .addBox(-12.0F, -11.0F, -56.0F, 24.0F, 2.0F, 136.0F)
            .texOffs(360, 0)
            .addBox(11.0F, -20.0F, -52.0F, 1.0F, 9.0F, 132.0F)
            .texOffs(312, 163)
            .addBox(11.0F, -36.0F, -52.0F, 1.0F, 2.0F, 132.0F)
            .texOffs(676, 297)
            .addBox(11.0F, -34.0F, 68.0F, 1.0F, 14.0F, 12.0F)
            .texOffs(276, 297)
            .addBox(11.0F, -34.0F, -52.0F, 1.0F, 14.0F, 34.0F)
            .texOffs(962, 297)
            .addBox(11.0F, -34.0F, 50.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(11.0F, -34.0F, 32.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(11.0F, -34.0F, 14.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(11.0F, -34.0F, -4.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(578, 163)
            .addBox(12.0F, -18.0F, -52.0F, 1.0F, 4.0F, 130.0F)
            .texOffs(360, 0)
            .addBox(-12.0F, -20.0F, -52.0F, 1.0F, 9.0F, 132.0F)
            .texOffs(312, 163)
            .addBox(-12.0F, -36.0F, -52.0F, 1.0F, 2.0F, 132.0F)
            .texOffs(676, 297)
            .addBox(-12.0F, -34.0F, 68.0F, 1.0F, 14.0F, 12.0F)
            .texOffs(276, 297)
            .addBox(-12.0F, -34.0F, -52.0F, 1.0F, 14.0F, 34.0F)
            .texOffs(962, 297)
            .addBox(-12.0F, -34.0F, 50.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(-12.0F, -34.0F, 32.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(-12.0F, -34.0F, 14.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(962, 297)
            .addBox(-12.0F, -34.0F, -4.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(578, 163)
            .addBox(-13.0F, -18.0F, -52.0F, 1.0F, 4.0F, 130.0F)
            .texOffs(630, 297)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(702, 297)
            .addBox(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(802, 297)
            .addBox(-11.0F, -22.0F, -60.0F, 22.0F, 11.0F, 8.0F)
            .texOffs(194, 419)
            .addBox(-11.0F, -36.0F, -60.0F, 22.0F, 2.0F, 8.0F)
            .texOffs(76, 419)
            .addBox(-10.0F, -19.0F, -66.0F, 20.0F, 8.0F, 6.0F)
            .texOffs(350, 419)
            .addBox(-10.0F, -33.0F, -66.0F, 20.0F, 2.0F, 6.0F)
            .texOffs(254, 419)
            .addBox(-8.0F, -16.0F, -71.0F, 16.0F, 5.0F, 5.0F)
            .texOffs(402, 419)
            .addBox(-8.0F, -30.0F, -71.0F, 16.0F, 2.0F, 5.0F)
            .texOffs(498, 419)
            .addBox(-6.0F, -13.0F, -75.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(530, 419)
            .addBox(-6.0F, -27.0F, -75.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(562, 419)
            .addBox(-4.0F, -14.0F, -78.0F, 8.0F, 3.0F, 3.0F)
            .texOffs(658, 419)
            .addBox(-4.0F, -24.0F, -78.0F, 8.0F, 2.0F, 3.0F)
            .texOffs(720, 419)
            .addBox(2.0F, -18.0F, -80.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(720, 419)
            .addBox(-5.0F, -18.0F, -80.0F, 3.0F, 3.0F, 2.0F)
            .texOffs(740, 419)
            .addBox(-3.0F, -13.0F, -80.0F, 6.0F, 2.0F, 2.0F)
            .texOffs(0, 163)
            .addBox(-12.0F, -38.0F, -52.0F, 24.0F, 2.0F, 132.0F)
            .texOffs(0, 297)
            .addBox(-9.0F, -40.0F, -40.0F, 18.0F, 2.0F, 120.0F)
            .texOffs(730, 419)
            .addBox(6.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(730, 419)
            .addBox(-9.0F, -17.0F, 80.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.05F))
            .texOffs(500, 297)
            .addBox(-11.0F, -12.0F, -56.0F, 22.0F, 1.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(128, 419)
            .addBox(-9.0F, -21.0F, -52.0F, 18.0F, 9.0F, 4.0F)
            .texOffs(614, 419)
            .addBox(-9.0F, -22.0F, -52.0F, 18.0F, 1.0F, 4.0F)
            .texOffs(680, 419)
            .addBox(-2.0F, -23.0F, -52.0F, 4.0F, 1.0F, 4.0F)
            .texOffs(756, 419)
            .addBox(-1.0F, -25.0F, -51.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(764, 419)
            .addBox(-8.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(764, 419)
            .addBox(-5.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(764, 419)
            .addBox(4.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(764, 419)
            .addBox(7.0F, -24.0F, -50.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
            .texOffs(696, 419)
            .addBox(5.0F, -23.0F, -52.0F, 3.0F, 1.0F, 4.0F)
            .texOffs(610, 419)
            .addBox(6.0F, -28.0F, -50.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(696, 419)
            .addBox(-8.0F, -23.0F, -52.0F, 3.0F, 1.0F, 4.0F)
            .texOffs(610, 419)
            .addBox(-7.0F, -28.0F, -50.0F, 1.0F, 5.0F, 1.0F)
            .texOffs(32, 419)
            .addBox(3.0F, -22.0F, -40.0F, 6.0F, 10.0F, 6.0F)
            .texOffs(336, 419)
            .addBox(3.0F, -30.0F, -34.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(32, 419)
            .addBox(-9.0F, -22.0F, -40.0F, 6.0F, 10.0F, 6.0F)
            .texOffs(336, 419)
            .addBox(-9.0F, -30.0F, -34.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(914, 297)
            .addBox(-4.0F, -42.0F, -22.0F, 8.0F, 2.0F, 16.0F)
            .texOffs(296, 419)
            .addBox(-6.0F, -42.0F, 18.0F, 12.0F, 2.0F, 8.0F)
            .texOffs(602, 419)
            .addBox(-1.0F, -46.0F, 22.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(602, 419)
            .addBox(-1.0F, -50.0F, 20.0F, 2.0F, 4.0F, 2.0F)
            .texOffs(444, 419)
            .addBox(-7.0F, -51.0F, 18.0F, 14.0F, 1.0F, 6.0F)
            .texOffs(798, 297)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(798, 297)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(484, 419)
            .addBox(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(484, 419)
            .addBox(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(484, 419)
            .addBox(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(798, 297)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(798, 297)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(484, 419)
            .addBox(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(484, 419)
            .addBox(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(484, 419)
            .addBox(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F)),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(594, 419).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(594, 419).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(594, 419).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(594, 419).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(594, 419).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(594, 419).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(594, 419).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(594, 419).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(56, 419).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(600, 297)
            .addBox(11.0F, -34.0F, 54.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(11.0F, -34.0F, 36.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(11.0F, -34.0F, 18.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(11.0F, -34.0F, 0.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(11.0F, -34.0F, -18.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(-12.0F, -34.0F, 54.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(-12.0F, -34.0F, 36.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(-12.0F, -34.0F, 18.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(-12.0F, -34.0F, 0.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(600, 297)
            .addBox(-12.0F, -34.0F, -18.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(738, 297)
            .addBox(-11.0F, -34.0F, -60.0F, 22.0F, 12.0F, 8.0F)
            .texOffs(862, 297)
            .addBox(-10.0F, -31.0F, -66.0F, 20.0F, 12.0F, 6.0F)
            .texOffs(972, 297)
            .addBox(-8.0F, -28.0F, -71.0F, 16.0F, 12.0F, 5.0F)
            .texOffs(0, 419)
            .addBox(-6.0F, -25.0F, -75.0F, 12.0F, 12.0F, 4.0F)
            .texOffs(172, 419)
            .addBox(-4.0F, -22.0F, -78.0F, 8.0F, 8.0F, 3.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 1024);
   }

   private static LayerDefinition createMetroCarLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(322, 0)
            .addBox(-10.0F, -9.0F, -80.0F, 20.0F, 3.0F, 160.0F)
            .texOffs(42, 493)
            .addBox(-9.0F, -7.0F, 41.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(138, 493)
            .addBox(3.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(138, 493)
            .addBox(-4.0F, -7.0F, 42.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(42, 493)
            .addBox(-9.0F, -7.0F, -71.0F, 18.0F, 2.0F, 30.0F)
            .texOffs(138, 493)
            .addBox(3.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(138, 493)
            .addBox(-4.0F, -7.0F, -70.0F, 1.0F, 4.0F, 28.0F, new CubeDeformation(0.05F))
            .texOffs(460, 493)
            .addBox(-7.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(460, 493)
            .addBox(5.0F, -10.0F, 80.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(478, 493)
            .addBox(-1.0F, -9.0F, 81.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(460, 493)
            .addBox(-7.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(460, 493)
            .addBox(5.0F, -10.0F, -83.0F, 2.0F, 3.0F, 3.0F)
            .texOffs(478, 493)
            .addBox(-1.0F, -9.0F, -84.0F, 2.0F, 2.0F, 3.0F)
            .texOffs(0, 169)
            .addBox(-12.0F, -11.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 0)
            .addBox(11.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .texOffs(356, 331)
            .addBox(11.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .texOffs(196, 493)
            .addBox(11.0F, -34.0F, -80.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(0, 493)
            .addBox(11.0F, -34.0F, 60.0F, 1.0F, 14.0F, 20.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, 24.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, 6.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, -12.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, -30.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(11.0F, -34.0F, -48.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(678, 331)
            .addBox(12.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(0, 0)
            .addBox(-12.0F, -20.0F, -80.0F, 1.0F, 9.0F, 160.0F)
            .texOffs(356, 331)
            .addBox(-12.0F, -36.0F, -80.0F, 1.0F, 2.0F, 160.0F)
            .texOffs(196, 493)
            .addBox(-12.0F, -34.0F, -80.0F, 1.0F, 14.0F, 18.0F)
            .texOffs(0, 493)
            .addBox(-12.0F, -34.0F, 60.0F, 1.0F, 14.0F, 20.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, 42.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, 24.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, 6.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, -12.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, -30.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(350, 493)
            .addBox(-12.0F, -34.0F, -48.0F, 1.0F, 14.0F, 4.0F)
            .texOffs(678, 331)
            .addBox(-13.0F, -17.0F, -78.0F, 1.0F, 3.0F, 156.0F)
            .texOffs(264, 493)
            .addBox(-11.0F, -36.0F, -80.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(310, 493)
            .addBox(-8.0F, -31.0F, -82.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(264, 493)
            .addBox(-11.0F, -36.0F, 79.0F, 22.0F, 25.0F, 1.0F)
            .texOffs(310, 493)
            .addBox(-8.0F, -31.0F, 80.0F, 16.0F, 19.0F, 2.0F)
            .texOffs(368, 169)
            .addBox(-12.0F, -38.0F, -80.0F, 24.0F, 2.0F, 160.0F)
            .texOffs(0, 331)
            .addBox(-9.0F, -40.0F, -80.0F, 18.0F, 2.0F, 160.0F)
            .texOffs(390, 493)
            .addBox(-2.0F, -42.0F, 32.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(390, 493)
            .addBox(-2.0F, -42.0F, -36.0F, 4.0F, 2.0F, 8.0F)
            .texOffs(346, 493)
            .addBox(13.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(346, 493)
            .addBox(13.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(434, 493)
            .addBox(13.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(13.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(13.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(346, 493)
            .addBox(13.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(346, 493)
            .addBox(13.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(434, 493)
            .addBox(13.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(13.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(13.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(346, 493)
            .addBox(-14.0F, -30.0F, -71.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(346, 493)
            .addBox(-14.0F, -30.0F, -76.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(434, 493)
            .addBox(-14.0F, -15.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(-14.0F, -20.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(-14.0F, -25.0F, -76.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(346, 493)
            .addBox(-14.0F, -30.0F, 75.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(346, 493)
            .addBox(-14.0F, -30.0F, 70.0F, 1.0F, 19.0F, 1.0F)
            .texOffs(434, 493)
            .addBox(-14.0F, -15.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(-14.0F, -20.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(434, 493)
            .addBox(-14.0F, -25.0F, 70.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(0.05F))
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, 47.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, 46.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, 52.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, 52.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, 29.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, 28.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, 34.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, 34.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, 11.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, 10.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, 16.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, 16.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, -7.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, -8.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, -2.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, -2.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, -25.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, -26.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, -20.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, -20.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(4.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(3.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(3.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(3.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(8.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(7.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(7.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(7.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-6.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-7.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-7.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-7.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F)
            .texOffs(448, 493)
            .addBox(-10.0F, -13.0F, -43.0F, 2.0F, 2.0F, 4.0F)
            .texOffs(414, 493)
            .addBox(-11.0F, -16.0F, -44.0F, 4.0F, 3.0F, 6.0F)
            .texOffs(380, 493)
            .addBox(-11.0F, -27.0F, -38.0F, 4.0F, 11.0F, 1.0F)
            .texOffs(488, 493)
            .addBox(-11.0F, -29.0F, -38.0F, 4.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_w0 = p_body.addOrReplaceChild(
         "w0", CubeListBuilder.create().texOffs(470, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w0_t0 = p_w0.addOrReplaceChild(
         "w0_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w0_t1 = p_w0.addOrReplaceChild(
         "w0_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w1 = p_body.addOrReplaceChild(
         "w1", CubeListBuilder.create().texOffs(470, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 66.0F)
      );
      PartDefinition p_w1_t0 = p_w1.addOrReplaceChild(
         "w1_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w1_t1 = p_w1.addOrReplaceChild(
         "w1_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w2 = p_body.addOrReplaceChild(
         "w2", CubeListBuilder.create().texOffs(470, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w2_t0 = p_w2.addOrReplaceChild(
         "w2_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w2_t1 = p_w2.addOrReplaceChild(
         "w2_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w3 = p_body.addOrReplaceChild(
         "w3", CubeListBuilder.create().texOffs(470, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, 46.0F)
      );
      PartDefinition p_w3_t0 = p_w3.addOrReplaceChild(
         "w3_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w3_t1 = p_w3.addOrReplaceChild(
         "w3_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w4 = p_body.addOrReplaceChild(
         "w4", CubeListBuilder.create().texOffs(470, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w4_t0 = p_w4.addOrReplaceChild(
         "w4_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w4_t1 = p_w4.addOrReplaceChild(
         "w4_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w5 = p_body.addOrReplaceChild(
         "w5", CubeListBuilder.create().texOffs(470, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -46.0F)
      );
      PartDefinition p_w5_t0 = p_w5.addOrReplaceChild(
         "w5_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w5_t1 = p_w5.addOrReplaceChild(
         "w5_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w6 = p_body.addOrReplaceChild(
         "w6", CubeListBuilder.create().texOffs(470, 493).addBox(0.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w6_t0 = p_w6.addOrReplaceChild(
         "w6_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w6_t1 = p_w6.addOrReplaceChild(
         "w6_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w7 = p_body.addOrReplaceChild(
         "w7", CubeListBuilder.create().texOffs(470, 493).addBox(-1.5F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F), PartPose.offset(-5.75F, -4.0F, -66.0F)
      );
      PartDefinition p_w7_t0 = p_w7.addOrReplaceChild(
         "w7_t0", CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w7_t1 = p_w7.addOrReplaceChild(
         "w7_t1",
         CubeListBuilder.create().texOffs(360, 493).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, 46.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, 28.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, 10.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, -8.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, -26.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, -44.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(11.0F, -34.0F, -62.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, 46.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, 28.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, 10.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, -8.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, -26.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, -44.0F, 1.0F, 14.0F, 14.0F)
            .texOffs(234, 493)
            .addBox(-12.0F, -34.0F, -62.0F, 1.0F, 14.0F, 14.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 1024, 1024);
   }

   public void pose(float wheelAngle) {
      for (int i = 0; i < this.wheels.size(); i++) {
         this.wheels.get(i).xRot = wheelAngle * (this.ratio != null && i < this.ratio.length ? this.ratio[i] : 1.0F);
      }
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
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
