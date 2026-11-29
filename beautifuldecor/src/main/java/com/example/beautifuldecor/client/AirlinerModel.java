package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.AirlinerEntity;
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

public class AirlinerModel extends EntityModel<AirlinerEntity> {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "airliner"), "main");
   public static final float SCALE = 4.0F;
   private final ModelPart root;
   private final ModelPart body;
   private final ModelPart glass;
   private final ModelPart[] fans;
   private final ModelPart[] wheels;
   private final ModelPart gearLeft;
   private final ModelPart gearRight;
   private final ModelPart gearNose;

   public AirlinerModel(ModelPart root) {
      this.root = root;
      this.body = root.getChild("body");
      this.glass = root.getChild("glass");
      this.fans = new ModelPart[]{
         this.body.getChild("eng0").getChild("fan0"),
         this.body.getChild("eng1").getChild("fan1"),
         this.body.getChild("eng2").getChild("fan2"),
         this.body.getChild("eng3").getChild("fan3")
      };
      this.wheels = new ModelPart[]{
         this.body.getChild("gear_ml").getChild("w_gear_ml_00"),
         this.body.getChild("gear_ml").getChild("w_gear_ml_01"),
         this.body.getChild("gear_ml").getChild("w_gear_ml_10"),
         this.body.getChild("gear_ml").getChild("w_gear_ml_11"),
         this.body.getChild("gear_mr").getChild("w_gear_mr_00"),
         this.body.getChild("gear_mr").getChild("w_gear_mr_01"),
         this.body.getChild("gear_mr").getChild("w_gear_mr_10"),
         this.body.getChild("gear_mr").getChild("w_gear_mr_11"),
         this.body.getChild("gear_nose").getChild("w_nose_0"),
         this.body.getChild("gear_nose").getChild("w_nose_1")
      };
      this.gearLeft = this.body.getChild("gear_ml");
      this.gearRight = this.body.getChild("gear_mr");
      this.gearNose = this.body.getChild("gear_nose");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      PartDefinition p_body = root.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -96.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -96.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -96.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -96.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -96.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -96.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -96.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -96.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -96.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -90.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -90.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -90.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -90.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -90.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -90.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -90.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -90.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -90.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -84.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -84.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -84.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -84.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -84.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -84.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -84.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -84.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -84.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -78.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -78.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -78.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -78.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -78.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -78.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -78.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -78.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -78.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -72.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -72.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -72.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -72.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -72.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -72.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -72.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -72.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -72.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -66.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -66.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -66.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -66.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -66.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -66.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -66.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -60.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -60.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -60.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -60.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -60.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -60.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -60.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -54.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -54.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -54.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -54.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -54.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -54.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -54.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -54.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -54.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -48.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -48.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -48.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -48.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -48.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -48.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -48.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -48.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -48.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -42.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -42.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -42.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -42.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -42.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -42.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -42.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -42.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -42.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(468, 43)
            .addBox(15.0F, -27.0F, -36.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(482, 43)
            .addBox(-16.0F, -27.0F, -36.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -36.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -36.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -36.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -36.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -36.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -36.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -36.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(496, 43)
            .addBox(15.0F, -27.0F, -30.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(0, 68)
            .addBox(-16.0F, -27.0F, -30.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -30.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -30.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -30.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -30.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -30.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -30.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -30.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(14, 68)
            .addBox(15.0F, -27.0F, -24.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(28, 68)
            .addBox(-16.0F, -27.0F, -24.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -24.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -24.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -24.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -24.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -24.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -24.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -24.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(42, 68)
            .addBox(15.0F, -27.0F, -18.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(56, 68)
            .addBox(-16.0F, -27.0F, -18.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -18.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -18.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -18.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -18.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -18.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -18.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -18.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(70, 68)
            .addBox(15.0F, -27.0F, -12.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(84, 68)
            .addBox(-16.0F, -27.0F, -12.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -12.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -12.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -12.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -12.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -12.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -12.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -12.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, -6.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, -6.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, -6.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, -6.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, -6.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, -6.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, -6.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, -6.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, -6.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 0.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 0.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 0.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 0.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 0.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 0.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 0.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 0.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 0.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(98, 68)
            .addBox(15.0F, -27.0F, 6.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(112, 68)
            .addBox(-16.0F, -27.0F, 6.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 6.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 6.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 6.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 6.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 6.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 6.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 6.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(126, 68)
            .addBox(15.0F, -27.0F, 12.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(140, 68)
            .addBox(-16.0F, -27.0F, 12.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 12.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 12.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 12.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 12.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 12.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 12.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 12.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(154, 68)
            .addBox(15.0F, -27.0F, 18.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(168, 68)
            .addBox(-16.0F, -27.0F, 18.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 18.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 18.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 18.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 18.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 18.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 18.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 18.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 24.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 24.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 24.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 24.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 24.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 24.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 24.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 24.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 24.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 30.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 30.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 30.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 30.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 30.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 30.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 30.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 30.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 30.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 36.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 36.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 36.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 36.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 36.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 36.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 36.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 36.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 36.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 42.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 42.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 42.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 42.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 42.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 42.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 42.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 42.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 42.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 48.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 48.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 48.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 48.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 48.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 48.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 48.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 48.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 48.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 54.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 54.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 54.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 54.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 54.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 54.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 54.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 60.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 60.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 60.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 60.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 60.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 60.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 60.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(440, 43)
            .addBox(15.0F, -27.0F, 66.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(454, 43)
            .addBox(-16.0F, -27.0F, 66.0F, 1.0F, 13.0F, 6.0F)
            .texOffs(120, 101)
            .addBox(-16.0F, -28.0F, 66.0F, 32.0F, 1.0F, 6.0F)
            .texOffs(268, 101)
            .addBox(-14.0F, -29.0F, 66.0F, 28.0F, 1.0F, 6.0F)
            .texOffs(336, 101)
            .addBox(-10.0F, -30.0F, 66.0F, 20.0F, 1.0F, 6.0F)
            .texOffs(196, 101)
            .addBox(-15.0F, -14.0F, 66.0F, 30.0F, 1.0F, 6.0F)
            .texOffs(246, 87)
            .addBox(-16.0F, -13.0F, 66.0F, 32.0F, 3.0F, 6.0F)
            .texOffs(392, 87)
            .addBox(-12.0F, -10.0F, 66.0F, 24.0F, 3.0F, 6.0F)
            .texOffs(388, 101)
            .addBox(-8.0F, -7.0F, 66.0F, 16.0F, 1.0F, 6.0F)
            .texOffs(140, 43)
            .addBox(15.0F, -27.0F, -66.0F, 1.0F, 13.0F, 12.0F)
            .texOffs(140, 43)
            .addBox(15.0F, -27.0F, 54.0F, 1.0F, 13.0F, 12.0F)
            .texOffs(166, 43)
            .addBox(-16.0F, -27.0F, -66.0F, 1.0F, 13.0F, 12.0F)
            .texOffs(166, 43)
            .addBox(-16.0F, -27.0F, 54.0F, 1.0F, 13.0F, 12.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -47.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -43.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -47.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -43.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -47.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -43.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -41.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -37.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -41.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -37.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -41.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -37.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -35.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -31.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -35.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -31.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -35.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -31.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -29.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -25.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -29.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -25.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -29.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -25.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -23.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -19.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -23.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -19.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -23.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -19.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -17.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -13.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -17.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -13.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -17.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -13.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -11.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -7.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -11.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -7.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -11.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -7.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, -5.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, -1.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, -5.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, -1.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, -5.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, -1.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 1.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 5.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 1.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 5.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 1.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 5.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 7.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 11.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 7.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 11.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 7.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 11.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 13.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 17.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 13.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 17.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 13.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 17.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 19.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 23.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 19.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 23.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 19.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 23.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 25.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 29.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 25.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 29.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 25.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 29.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 31.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 35.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 31.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 35.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 31.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 35.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 37.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 41.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 37.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 41.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 37.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 41.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(9.0F, -16.0F, 43.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(9.0F, -22.0F, 47.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(0, 110)
            .addBox(-6.0F, -16.0F, 43.0F, 12.0F, 2.0F, 4.0F)
            .texOffs(432, 101)
            .addBox(-6.0F, -22.0F, 47.0F, 12.0F, 6.0F, 1.0F)
            .texOffs(32, 110)
            .addBox(-15.0F, -16.0F, 43.0F, 6.0F, 2.0F, 4.0F)
            .texOffs(480, 101)
            .addBox(-15.0F, -22.0F, 47.0F, 6.0F, 6.0F, 1.0F)
            .texOffs(458, 101)
            .addBox(7.0F, -19.0F, -83.0F, 6.0F, 2.0F, 5.0F)
            .texOffs(20, 101)
            .addBox(7.0F, -27.0F, -78.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(52, 110)
            .addBox(8.0F, -17.0F, -82.0F, 4.0F, 3.0F, 3.0F)
            .texOffs(458, 101)
            .addBox(-13.0F, -19.0F, -83.0F, 6.0F, 2.0F, 5.0F)
            .texOffs(20, 101)
            .addBox(-13.0F, -27.0F, -78.0F, 6.0F, 8.0F, 1.0F)
            .texOffs(66, 110)
            .addBox(-12.0F, -17.0F, -82.0F, 4.0F, 3.0F, 3.0F)
            .texOffs(246, 68)
            .addBox(-3.0F, -18.0F, -90.0F, 6.0F, 4.0F, 14.0F)
            .texOffs(322, 87)
            .addBox(-15.0F, -21.0F, -95.0F, 30.0F, 4.0F, 5.0F)
            .texOffs(232, 110)
            .addBox(-1.0F, -19.0F, -82.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(240, 110)
            .addBox(-1.0F, -20.0F, -82.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(248, 110)
            .addBox(1.0F, -19.0F, -86.0F, 2.0F, 1.0F, 2.0F)
            .texOffs(140, 110)
            .addBox(-12.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(146, 110)
            .addBox(-9.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(152, 110)
            .addBox(-6.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(158, 110)
            .addBox(6.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(164, 110)
            .addBox(9.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(170, 110)
            .addBox(12.0F, -21.0F, -90.0F, 2.0F, 3.0F, 1.0F)
            .texOffs(104, 110)
            .addBox(-3.0F, -22.0F, -88.0F, 1.0F, 4.0F, 2.0F)
            .texOffs(110, 110)
            .addBox(-1.0F, -22.0F, -88.0F, 1.0F, 4.0F, 2.0F)
            .texOffs(52, 87)
            .addBox(-6.0F, -27.0F, -90.0F, 12.0F, 3.0F, 10.0F)
            .texOffs(370, 43)
            .addBox(-14.0F, -20.0F, -103.0F, 28.0F, 12.0F, 7.0F)
            .texOffs(286, 68)
            .addBox(-12.0F, -19.0F, -110.0F, 24.0F, 10.0F, 7.0F)
            .texOffs(448, 68)
            .addBox(-10.0F, -18.0F, -116.0F, 20.0F, 8.0F, 6.0F)
            .texOffs(136, 87)
            .addBox(-7.0F, -17.0F, -121.0F, 14.0F, 6.0F, 5.0F)
            .texOffs(42, 101)
            .addBox(-4.0F, -16.0F, -125.0F, 8.0F, 4.0F, 4.0F)
            .texOffs(256, 110)
            .addBox(10.0F, -13.0F, -111.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(262, 110)
            .addBox(-12.0F, -13.0F, -111.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(290, 0)
            .addBox(-14.0F, -29.0F, 72.0F, 28.0F, 18.0F, 12.0F)
            .texOffs(422, 0)
            .addBox(-11.0F, -28.0F, 84.0F, 22.0F, 14.0F, 12.0F)
            .texOffs(192, 43)
            .addBox(-7.0F, -27.0F, 96.0F, 14.0F, 10.0F, 12.0F)
            .texOffs(348, 68)
            .addBox(-4.0F, -26.0F, 108.0F, 8.0F, 6.0F, 10.0F)
            .texOffs(80, 110)
            .addBox(-2.0F, -25.0F, 118.0F, 4.0F, 4.0F, 2.0F)
            .texOffs(0, 0)
            .addBox(-1.0F, -45.0F, 84.0F, 2.0F, 19.0F, 24.0F)
            .texOffs(156, 0)
            .addBox(-1.0F, -59.0F, 90.0F, 2.0F, 14.0F, 18.0F)
            .texOffs(244, 43)
            .addBox(-1.0F, -68.0F, 96.0F, 2.0F, 9.0F, 12.0F)
            .texOffs(116, 110)
            .addBox(-1.0F, -70.0F, 100.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(182, 68)
            .addBox(10.0F, -28.0F, 90.0F, 16.0F, 2.0F, 16.0F)
            .texOffs(182, 68)
            .addBox(-26.0F, -28.0F, 90.0F, 16.0F, 2.0F, 16.0F)
            .texOffs(0, 87)
            .addBox(26.0F, -28.0F, 98.0F, 14.0F, 2.0F, 12.0F)
            .texOffs(0, 87)
            .addBox(-40.0F, -28.0F, 98.0F, 14.0F, 2.0F, 12.0F)
            .texOffs(96, 87)
            .addBox(40.0F, -28.0F, 102.0F, 10.0F, 2.0F, 10.0F)
            .texOffs(96, 87)
            .addBox(-50.0F, -28.0F, 102.0F, 10.0F, 2.0F, 10.0F)
            .texOffs(52, 0)
            .addBox(16.0F, -13.0F, -20.0F, 20.0F, 3.0F, 32.0F)
            .texOffs(52, 0)
            .addBox(-36.0F, -13.0F, -20.0F, 20.0F, 3.0F, 32.0F)
            .texOffs(196, 0)
            .addBox(36.0F, -13.0F, -8.0F, 20.0F, 3.0F, 27.0F)
            .texOffs(196, 0)
            .addBox(-56.0F, -13.0F, -8.0F, 20.0F, 3.0F, 27.0F)
            .texOffs(0, 43)
            .addBox(56.0F, -13.0F, 4.0F, 20.0F, 3.0F, 22.0F)
            .texOffs(0, 43)
            .addBox(-76.0F, -13.0F, 4.0F, 20.0F, 3.0F, 22.0F)
            .texOffs(296, 43)
            .addBox(76.0F, -13.0F, 16.0F, 20.0F, 2.0F, 17.0F)
            .texOffs(296, 43)
            .addBox(-96.0F, -13.0F, 16.0F, 20.0F, 2.0F, 17.0F)
            .texOffs(384, 68)
            .addBox(96.0F, -13.0F, 28.0F, 20.0F, 2.0F, 12.0F)
            .texOffs(384, 68)
            .addBox(-116.0F, -13.0F, 28.0F, 20.0F, 2.0F, 12.0F)
            .texOffs(272, 43)
            .addBox(114.0F, -23.0F, 30.0F, 2.0F, 10.0F, 10.0F)
            .texOffs(272, 43)
            .addBox(-116.0F, -23.0F, 30.0F, 2.0F, 10.0F, 10.0F)
            .texOffs(124, 110)
            .addBox(116.0F, -13.0F, 35.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(132, 110)
            .addBox(-118.0F, -13.0F, 35.0F, 2.0F, 2.0F, 2.0F)
            .texOffs(268, 110)
            .addBox(16.0F, -13.0F, -21.0F, 2.0F, 2.0F, 1.0F)
            .texOffs(268, 110)
            .addBox(-18.0F, -13.0F, -21.0F, 2.0F, 2.0F, 1.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_frame = p_body.addOrReplaceChild(
         "ws_frame",
         CubeListBuilder.create()
            .texOffs(174, 87)
            .addBox(13.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(182, 87)
            .addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(190, 87)
            .addBox(-15.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(176, 110)
            .addBox(-13.0F, -1.0F, -1.0F, 26.0F, 1.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -20.0F, -97.0F, -0.524F, 0.0F, 0.0F)
      );
      PartDefinition p_eng0 = p_body.addOrReplaceChild(
         "eng0",
         CubeListBuilder.create()
            .texOffs(84, 43)
            .addBox(-5.0F, -3.5F, 0.0F, 10.0F, 7.0F, 18.0F)
            .texOffs(370, 0)
            .addBox(-4.0F, -4.5F, 0.0F, 8.0F, 9.0F, 18.0F)
            .texOffs(84, 101)
            .addBox(-3.0F, -3.0F, 18.0F, 6.0F, 6.0F, 2.0F)
            .texOffs(92, 110)
            .addBox(-2.0F, -2.0F, 20.0F, 4.0F, 4.0F, 2.0F),
         PartPose.offset(40.0F, -7.5F, -18.0F)
      );
      PartDefinition p_fan0 = p_eng0.addOrReplaceChild(
         "fan0", CubeListBuilder.create().texOffs(66, 101).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -0.5F)
      );
      PartDefinition p_eng1 = p_body.addOrReplaceChild(
         "eng1",
         CubeListBuilder.create()
            .texOffs(84, 43)
            .addBox(-5.0F, -3.5F, 0.0F, 10.0F, 7.0F, 18.0F)
            .texOffs(370, 0)
            .addBox(-4.0F, -4.5F, 0.0F, 8.0F, 9.0F, 18.0F)
            .texOffs(84, 101)
            .addBox(-3.0F, -3.0F, 18.0F, 6.0F, 6.0F, 2.0F)
            .texOffs(92, 110)
            .addBox(-2.0F, -2.0F, 20.0F, 4.0F, 4.0F, 2.0F),
         PartPose.offset(68.0F, -7.5F, -6.0F)
      );
      PartDefinition p_fan1 = p_eng1.addOrReplaceChild(
         "fan1", CubeListBuilder.create().texOffs(66, 101).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -0.5F)
      );
      PartDefinition p_eng2 = p_body.addOrReplaceChild(
         "eng2",
         CubeListBuilder.create()
            .texOffs(84, 43)
            .addBox(-5.0F, -3.5F, 0.0F, 10.0F, 7.0F, 18.0F)
            .texOffs(370, 0)
            .addBox(-4.0F, -4.5F, 0.0F, 8.0F, 9.0F, 18.0F)
            .texOffs(84, 101)
            .addBox(-3.0F, -3.0F, 18.0F, 6.0F, 6.0F, 2.0F)
            .texOffs(92, 110)
            .addBox(-2.0F, -2.0F, 20.0F, 4.0F, 4.0F, 2.0F),
         PartPose.offset(-40.0F, -7.5F, -18.0F)
      );
      PartDefinition p_fan2 = p_eng2.addOrReplaceChild(
         "fan2", CubeListBuilder.create().texOffs(66, 101).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -0.5F)
      );
      PartDefinition p_eng3 = p_body.addOrReplaceChild(
         "eng3",
         CubeListBuilder.create()
            .texOffs(84, 43)
            .addBox(-5.0F, -3.5F, 0.0F, 10.0F, 7.0F, 18.0F)
            .texOffs(370, 0)
            .addBox(-4.0F, -4.5F, 0.0F, 8.0F, 9.0F, 18.0F)
            .texOffs(84, 101)
            .addBox(-3.0F, -3.0F, 18.0F, 6.0F, 6.0F, 2.0F)
            .texOffs(92, 110)
            .addBox(-2.0F, -2.0F, 20.0F, 4.0F, 4.0F, 2.0F),
         PartPose.offset(-68.0F, -7.5F, -6.0F)
      );
      PartDefinition p_fan3 = p_eng3.addOrReplaceChild(
         "fan3", CubeListBuilder.create().texOffs(66, 101).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -0.5F)
      );
      PartDefinition p_gear_ml = p_body.addOrReplaceChild(
         "gear_ml",
         CubeListBuilder.create()
            .texOffs(198, 87)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(0, 101)
            .addBox(-1.0F, 8.0F, -4.0F, 2.0F, 1.0F, 8.0F)
            .texOffs(274, 110)
            .addBox(-3.0F, 8.0F, -3.5F, 6.0F, 1.0F, 1.0F)
            .texOffs(274, 110)
            .addBox(-3.0F, 8.0F, 2.5F, 6.0F, 1.0F, 1.0F),
         PartPose.offset(9.0F, -12.0F, 6.0F)
      );
      PartDefinition p_w_gear_ml_00 = p_gear_ml.addOrReplaceChild("w_gear_ml_00", CubeListBuilder.create(), PartPose.offset(2.5F, 8.5F, -3.0F));
      PartDefinition p_w_gear_ml_00_t0 = p_w_gear_ml_00.addOrReplaceChild(
         "w_gear_ml_00_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_00_t1 = p_w_gear_ml_00.addOrReplaceChild(
         "w_gear_ml_00_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_00_t2 = p_w_gear_ml_00.addOrReplaceChild(
         "w_gear_ml_00_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_00_t3 = p_w_gear_ml_00.addOrReplaceChild(
         "w_gear_ml_00_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_01 = p_gear_ml.addOrReplaceChild("w_gear_ml_01", CubeListBuilder.create(), PartPose.offset(2.5F, 8.5F, 3.0F));
      PartDefinition p_w_gear_ml_01_t0 = p_w_gear_ml_01.addOrReplaceChild(
         "w_gear_ml_01_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_01_t1 = p_w_gear_ml_01.addOrReplaceChild(
         "w_gear_ml_01_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_01_t2 = p_w_gear_ml_01.addOrReplaceChild(
         "w_gear_ml_01_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_01_t3 = p_w_gear_ml_01.addOrReplaceChild(
         "w_gear_ml_01_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_10 = p_gear_ml.addOrReplaceChild("w_gear_ml_10", CubeListBuilder.create(), PartPose.offset(-2.5F, 8.5F, -3.0F));
      PartDefinition p_w_gear_ml_10_t0 = p_w_gear_ml_10.addOrReplaceChild(
         "w_gear_ml_10_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_10_t1 = p_w_gear_ml_10.addOrReplaceChild(
         "w_gear_ml_10_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_10_t2 = p_w_gear_ml_10.addOrReplaceChild(
         "w_gear_ml_10_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_10_t3 = p_w_gear_ml_10.addOrReplaceChild(
         "w_gear_ml_10_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_11 = p_gear_ml.addOrReplaceChild("w_gear_ml_11", CubeListBuilder.create(), PartPose.offset(-2.5F, 8.5F, 3.0F));
      PartDefinition p_w_gear_ml_11_t0 = p_w_gear_ml_11.addOrReplaceChild(
         "w_gear_ml_11_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_11_t1 = p_w_gear_ml_11.addOrReplaceChild(
         "w_gear_ml_11_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_11_t2 = p_w_gear_ml_11.addOrReplaceChild(
         "w_gear_ml_11_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_ml_11_t3 = p_w_gear_ml_11.addOrReplaceChild(
         "w_gear_ml_11_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_gear_mr = p_body.addOrReplaceChild(
         "gear_mr",
         CubeListBuilder.create()
            .texOffs(198, 87)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F)
            .texOffs(0, 101)
            .addBox(-1.0F, 8.0F, -4.0F, 2.0F, 1.0F, 8.0F)
            .texOffs(274, 110)
            .addBox(-3.0F, 8.0F, -3.5F, 6.0F, 1.0F, 1.0F)
            .texOffs(274, 110)
            .addBox(-3.0F, 8.0F, 2.5F, 6.0F, 1.0F, 1.0F),
         PartPose.offset(-9.0F, -12.0F, 6.0F)
      );
      PartDefinition p_w_gear_mr_00 = p_gear_mr.addOrReplaceChild("w_gear_mr_00", CubeListBuilder.create(), PartPose.offset(2.5F, 8.5F, -3.0F));
      PartDefinition p_w_gear_mr_00_t0 = p_w_gear_mr_00.addOrReplaceChild(
         "w_gear_mr_00_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_00_t1 = p_w_gear_mr_00.addOrReplaceChild(
         "w_gear_mr_00_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_00_t2 = p_w_gear_mr_00.addOrReplaceChild(
         "w_gear_mr_00_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_00_t3 = p_w_gear_mr_00.addOrReplaceChild(
         "w_gear_mr_00_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_01 = p_gear_mr.addOrReplaceChild("w_gear_mr_01", CubeListBuilder.create(), PartPose.offset(2.5F, 8.5F, 3.0F));
      PartDefinition p_w_gear_mr_01_t0 = p_w_gear_mr_01.addOrReplaceChild(
         "w_gear_mr_01_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_01_t1 = p_w_gear_mr_01.addOrReplaceChild(
         "w_gear_mr_01_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_01_t2 = p_w_gear_mr_01.addOrReplaceChild(
         "w_gear_mr_01_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_01_t3 = p_w_gear_mr_01.addOrReplaceChild(
         "w_gear_mr_01_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_10 = p_gear_mr.addOrReplaceChild("w_gear_mr_10", CubeListBuilder.create(), PartPose.offset(-2.5F, 8.5F, -3.0F));
      PartDefinition p_w_gear_mr_10_t0 = p_w_gear_mr_10.addOrReplaceChild(
         "w_gear_mr_10_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_10_t1 = p_w_gear_mr_10.addOrReplaceChild(
         "w_gear_mr_10_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_10_t2 = p_w_gear_mr_10.addOrReplaceChild(
         "w_gear_mr_10_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_10_t3 = p_w_gear_mr_10.addOrReplaceChild(
         "w_gear_mr_10_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_11 = p_gear_mr.addOrReplaceChild("w_gear_mr_11", CubeListBuilder.create(), PartPose.offset(-2.5F, 8.5F, 3.0F));
      PartDefinition p_w_gear_mr_11_t0 = p_w_gear_mr_11.addOrReplaceChild(
         "w_gear_mr_11_t0",
         CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_11_t1 = p_w_gear_mr_11.addOrReplaceChild(
         "w_gear_mr_11_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_11_t2 = p_w_gear_mr_11.addOrReplaceChild(
         "w_gear_mr_11_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_gear_mr_11_t3 = p_w_gear_mr_11.addOrReplaceChild(
         "w_gear_mr_11_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_gear_nose = p_body.addOrReplaceChild(
         "gear_nose",
         CubeListBuilder.create()
            .texOffs(34, 101)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(274, 110)
            .addBox(-3.0F, 6.0F, -0.5F, 6.0F, 1.0F, 1.0F),
         PartPose.offset(0.0F, -10.0F, -70.0F)
      );
      PartDefinition p_w_nose_0 = p_gear_nose.addOrReplaceChild("w_nose_0", CubeListBuilder.create(), PartPose.offset(2.0F, 6.5F, 0.0F));
      PartDefinition p_w_nose_0_t0 = p_w_nose_0.addOrReplaceChild(
         "w_nose_0_t0", CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_0_t1 = p_w_nose_0.addOrReplaceChild(
         "w_nose_0_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_0_t2 = p_w_nose_0.addOrReplaceChild(
         "w_nose_0_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_0_t3 = p_w_nose_0.addOrReplaceChild(
         "w_nose_0_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_1 = p_gear_nose.addOrReplaceChild("w_nose_1", CubeListBuilder.create(), PartPose.offset(-2.0F, 6.5F, 0.0F));
      PartDefinition p_w_nose_1_t0 = p_w_nose_1.addOrReplaceChild(
         "w_nose_1_t0", CubeListBuilder.create().texOffs(206, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_1_t1 = p_w_nose_1.addOrReplaceChild(
         "w_nose_1_t1",
         CubeListBuilder.create().texOffs(216, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.785F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_1_t2 = p_w_nose_1.addOrReplaceChild(
         "w_nose_1_t2",
         CubeListBuilder.create().texOffs(226, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.571F, 0.0F, 0.0F)
      );
      PartDefinition p_w_nose_1_t3 = p_w_nose_1.addOrReplaceChild(
         "w_nose_1_t3",
         CubeListBuilder.create().texOffs(236, 87).addBox(-1.0F, -3.5F, -1.5F, 2.0F, 7.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.356F, 0.0F, 0.0F)
      );
      PartDefinition p_glass = root.addOrReplaceChild(
         "glass",
         CubeListBuilder.create()
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -95.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -95.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -89.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -89.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -83.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -83.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -77.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -77.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -71.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -71.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -53.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -53.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -47.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -47.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -41.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -41.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -35.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -35.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -29.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -29.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -23.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -23.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -17.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -17.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -11.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -11.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, -5.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, -5.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 1.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 1.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 7.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 7.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 13.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 13.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 19.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 19.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 25.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 25.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 31.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 31.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 37.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 37.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 43.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 43.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 49.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 49.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(100, 101)
            .addBox(15.0F, -21.0F, 67.0F, 1.0F, 4.0F, 4.0F)
            .texOffs(110, 101)
            .addBox(-16.0F, -21.0F, 67.0F, 1.0F, 4.0F, 4.0F),
         PartPose.offset(0.0F, 24.0F, 0.0F)
      );
      PartDefinition p_ws_glass = p_glass.addOrReplaceChild(
         "ws_glass",
         CubeListBuilder.create()
            .texOffs(452, 87)
            .addBox(1.0F, -8.5F, -0.5F, 12.0F, 8.0F, 1.0F)
            .texOffs(478, 87)
            .addBox(-13.0F, -8.5F, -0.5F, 12.0F, 8.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -20.0F, -97.0F, -0.524F, 0.0F, 0.0F)
      );
      return LayerDefinition.create(mesh, 512, 512);
   }

   public void pose(float fanAngle, float wheelAngle, float gear) {
      for (ModelPart fan : this.fans) {
         fan.zRot = fanAngle;
      }

      for (ModelPart wheel : this.wheels) {
         wheel.xRot = wheelAngle;
      }

      float fold = gear * 1.5708F;
      this.gearLeft.zRot = 1.0F * fold;
      this.gearRight.zRot = -1.0F * fold;
      this.gearNose.xRot = 1.0F * fold;
   }

   public void showGlass(boolean glassPass) {
      this.body.visible = !glassPass;
      this.glass.visible = glassPass;
   }

   public void setupAnim(AirlinerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
   }

   public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
      this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
