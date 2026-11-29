package com.example.beautifuldecor.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class CraneModel {
   public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("beautifuldecor", "tower_crane"), "main");
   public static final int JIB_SEGMENTS = 40;
   public final ModelPart base;
   public final ModelPart towerSeg;
   public final ModelPart head;
   public final ModelPart glass;
   public final ModelPart lamps;
   public final ModelPart trolley;
   public final ModelPart rope;
   public final ModelPart hook;
   public final ModelPart barX;
   public final ModelPart barZ;
   public final ModelPart plateX;
   public final ModelPart plateZ;
   public final ModelPart panel;
   public final ModelPart console;
   public final ModelPart pendantF;
   public final ModelPart pendantB;

   public CraneModel(ModelPart root) {
      this.base = root.getChild("base");
      this.towerSeg = root.getChild("tower_seg");
      this.head = root.getChild("head");
      this.glass = root.getChild("glass");
      this.lamps = root.getChild("lamps");
      this.trolley = root.getChild("trolley");
      this.rope = root.getChild("rope");
      this.hook = root.getChild("hook");
      this.barX = root.getChild("bar_x");
      this.barZ = root.getChild("bar_z");
      this.plateX = root.getChild("plate_x");
      this.plateZ = root.getChild("plate_z");
      this.panel = root.getChild("panel");
      this.console = root.getChild("console");
      this.pendantF = root.getChild("pendant_f");
      this.pendantB = root.getChild("pendant_b");
   }

   private static int v(int slot) {
      return 72 + 80 * slot;
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition r = mesh.getRoot();
      r.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, v(1)).addBox(-36.0F, -8.0F, -36.0F, 72.0F, 8.0F, 72.0F), PartPose.ZERO);
      r.addOrReplaceChild("tower_seg", CubeListBuilder.create().texOffs(0, 0).addBox(-24.0F, -16.0F, -24.0F, 48.0F, 16.0F, 48.0F), PartPose.ZERO);
      CubeListBuilder h = CubeListBuilder.create();
      h.texOffs(0, v(1)).addBox(-24.0F, -4.0F, -32.0F, 88.0F, 4.0F, 64.0F);
      h.texOffs(0, v(0)).addBox(-12.0F, -24.0F, -12.0F, 24.0F, 20.0F, 24.0F);
      h.texOffs(0, v(0)).addBox(-5.0F, -88.0F, -5.0F, 10.0F, 64.0F, 10.0F);

      for (int i = 0; i < 40; i++) {
         h.texOffs(0, v(0)).addBox(-4.0F, -14.0F, -12 - 16 * (i + 1), 8.0F, 10.0F, 16.0F);
      }

      for (int i = 0; i < 12; i++) {
         h.texOffs(0, v(0)).addBox(-4.0F, -14.0F, 12 + 16 * i, 8.0F, 10.0F, 16.0F);
      }

      h.texOffs(0, v(4)).addBox(-12.0F, -22.0F, 176.0F, 24.0F, 18.0F, 24.0F);
      h.texOffs(0, v(3)).addBox(12.0F, -6.0F, -28.0F, 48.0F, 2.0F, 40.0F);
      h.texOffs(0, v(3)).addBox(12.0F, -52.0F, -28.0F, 48.0F, 2.0F, 40.0F);

      for (int[] p : new int[][]{{12, -28}, {58, -28}, {12, 10}, {58, 10}}) {
         h.texOffs(0, v(3)).addBox(p[0], -50.0F, p[1], 2.0F, 44.0F, 2.0F);
      }

      h.texOffs(0, v(1)).addBox(30.0F, -12.0F, -6.0F, 12.0F, 6.0F, 12.0F);
      h.texOffs(0, v(1)).addBox(30.0F, -20.0F, 6.0F, 12.0F, 14.0F, 2.0F);
      r.addOrReplaceChild("head", h, PartPose.ZERO);
      CubeListBuilder g = CubeListBuilder.create();
      g.texOffs(0, v(6)).addBox(14.0F, -48.0F, -28.0F, 44.0F, 40.0F, 1.0F);
      g.texOffs(0, v(6)).addBox(14.0F, -48.0F, 10.0F, 44.0F, 40.0F, 1.0F);
      g.texOffs(0, v(6)).addBox(59.0F, -48.0F, -26.0F, 1.0F, 40.0F, 36.0F);
      g.texOffs(0, v(6)).addBox(12.0F, -48.0F, -26.0F, 1.0F, 40.0F, 36.0F);
      r.addOrReplaceChild("glass", g, PartPose.ZERO);
      CubeListBuilder l = CubeListBuilder.create();
      l.texOffs(0, v(3)).addBox(32.0F, -57.0F, -30.0F, 8.0F, 4.0F, 4.0F);
      l.texOffs(0, v(3)).addBox(-3.0F, -8.0F, -656.0F, 6.0F, 4.0F, 4.0F);
      l.texOffs(0, v(3)).addBox(-3.0F, -8.0F, 206.0F, 6.0F, 4.0F, 4.0F);
      r.addOrReplaceChild("lamps", l, PartPose.ZERO);
      r.addOrReplaceChild("panel", CubeListBuilder.create().texOffs(0, 880).addBox(-14.0F, -13.0F, -0.5F, 28.0F, 26.0F, 1.0F), PartPose.ZERO);
      r.addOrReplaceChild("console", CubeListBuilder.create().texOffs(64, 880).addBox(-8.0F, -4.0F, -0.5F, 16.0F, 8.0F, 1.0F), PartPose.ZERO);
      r.addOrReplaceChild("pendant_f", CubeListBuilder.create().texOffs(0, v(5)).addBox(-0.5F, -0.5F, -16.0F, 1.0F, 1.0F, 16.0F), PartPose.ZERO);
      r.addOrReplaceChild("pendant_b", CubeListBuilder.create().texOffs(0, v(5)).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 16.0F), PartPose.ZERO);
      r.addOrReplaceChild("trolley", CubeListBuilder.create().texOffs(0, v(1)).addBox(-7.0F, -4.0F, -7.0F, 14.0F, 5.0F, 14.0F), PartPose.ZERO);
      r.addOrReplaceChild("rope", CubeListBuilder.create().texOffs(0, v(5)).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 16.0F, 1.0F), PartPose.ZERO);
      r.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(0, v(1)).addBox(-4.0F, -6.0F, -4.0F, 8.0F, 6.0F, 8.0F), PartPose.ZERO);
      r.addOrReplaceChild("bar_x", CubeListBuilder.create().texOffs(0, v(8)).addBox(-8.0F, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F), PartPose.ZERO);
      r.addOrReplaceChild("bar_z", CubeListBuilder.create().texOffs(0, v(8)).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 16.0F), PartPose.ZERO);
      r.addOrReplaceChild("plate_x", CubeListBuilder.create().texOffs(0, v(5)).addBox(-8.0F, 0.0F, -0.5F, 16.0F, 16.0F, 1.0F), PartPose.ZERO);
      r.addOrReplaceChild("plate_z", CubeListBuilder.create().texOffs(0, v(5)).addBox(-0.5F, 0.0F, -8.0F, 1.0F, 16.0F, 16.0F), PartPose.ZERO);
      return LayerDefinition.create(mesh, 384, 912);
   }
}
