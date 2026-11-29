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
      this.base = root.m_171324_("base");
      this.towerSeg = root.m_171324_("tower_seg");
      this.head = root.m_171324_("head");
      this.glass = root.m_171324_("glass");
      this.lamps = root.m_171324_("lamps");
      this.trolley = root.m_171324_("trolley");
      this.rope = root.m_171324_("rope");
      this.hook = root.m_171324_("hook");
      this.barX = root.m_171324_("bar_x");
      this.barZ = root.m_171324_("bar_z");
      this.plateX = root.m_171324_("plate_x");
      this.plateZ = root.m_171324_("plate_z");
      this.panel = root.m_171324_("panel");
      this.console = root.m_171324_("console");
      this.pendantF = root.m_171324_("pendant_f");
      this.pendantB = root.m_171324_("pendant_b");
   }

   private static int v(int slot) {
      return 72 + 80 * slot;
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition r = mesh.m_171576_();
      r.m_171599_("base", CubeListBuilder.m_171558_().m_171514_(0, v(1)).m_171481_(-36.0F, -8.0F, -36.0F, 72.0F, 8.0F, 72.0F), PartPose.f_171404_);
      r.m_171599_("tower_seg", CubeListBuilder.m_171558_().m_171514_(0, 0).m_171481_(-24.0F, -16.0F, -24.0F, 48.0F, 16.0F, 48.0F), PartPose.f_171404_);
      CubeListBuilder h = CubeListBuilder.m_171558_();
      h.m_171514_(0, v(1)).m_171481_(-24.0F, -4.0F, -32.0F, 88.0F, 4.0F, 64.0F);
      h.m_171514_(0, v(0)).m_171481_(-12.0F, -24.0F, -12.0F, 24.0F, 20.0F, 24.0F);
      h.m_171514_(0, v(0)).m_171481_(-5.0F, -88.0F, -5.0F, 10.0F, 64.0F, 10.0F);

      for (int i = 0; i < 40; i++) {
         h.m_171514_(0, v(0)).m_171481_(-4.0F, -14.0F, -12 - 16 * (i + 1), 8.0F, 10.0F, 16.0F);
      }

      for (int i = 0; i < 12; i++) {
         h.m_171514_(0, v(0)).m_171481_(-4.0F, -14.0F, 12 + 16 * i, 8.0F, 10.0F, 16.0F);
      }

      h.m_171514_(0, v(4)).m_171481_(-12.0F, -22.0F, 176.0F, 24.0F, 18.0F, 24.0F);
      h.m_171514_(0, v(3)).m_171481_(12.0F, -6.0F, -28.0F, 48.0F, 2.0F, 40.0F);
      h.m_171514_(0, v(3)).m_171481_(12.0F, -52.0F, -28.0F, 48.0F, 2.0F, 40.0F);

      for (int[] p : new int[][]{{12, -28}, {58, -28}, {12, 10}, {58, 10}}) {
         h.m_171514_(0, v(3)).m_171481_(p[0], -50.0F, p[1], 2.0F, 44.0F, 2.0F);
      }

      h.m_171514_(0, v(1)).m_171481_(30.0F, -12.0F, -6.0F, 12.0F, 6.0F, 12.0F);
      h.m_171514_(0, v(1)).m_171481_(30.0F, -20.0F, 6.0F, 12.0F, 14.0F, 2.0F);
      r.m_171599_("head", h, PartPose.f_171404_);
      CubeListBuilder g = CubeListBuilder.m_171558_();
      g.m_171514_(0, v(6)).m_171481_(14.0F, -48.0F, -28.0F, 44.0F, 40.0F, 1.0F);
      g.m_171514_(0, v(6)).m_171481_(14.0F, -48.0F, 10.0F, 44.0F, 40.0F, 1.0F);
      g.m_171514_(0, v(6)).m_171481_(59.0F, -48.0F, -26.0F, 1.0F, 40.0F, 36.0F);
      g.m_171514_(0, v(6)).m_171481_(12.0F, -48.0F, -26.0F, 1.0F, 40.0F, 36.0F);
      r.m_171599_("glass", g, PartPose.f_171404_);
      CubeListBuilder l = CubeListBuilder.m_171558_();
      l.m_171514_(0, v(3)).m_171481_(32.0F, -57.0F, -30.0F, 8.0F, 4.0F, 4.0F);
      l.m_171514_(0, v(3)).m_171481_(-3.0F, -8.0F, -656.0F, 6.0F, 4.0F, 4.0F);
      l.m_171514_(0, v(3)).m_171481_(-3.0F, -8.0F, 206.0F, 6.0F, 4.0F, 4.0F);
      r.m_171599_("lamps", l, PartPose.f_171404_);
      r.m_171599_("panel", CubeListBuilder.m_171558_().m_171514_(0, 880).m_171481_(-14.0F, -13.0F, -0.5F, 28.0F, 26.0F, 1.0F), PartPose.f_171404_);
      r.m_171599_("console", CubeListBuilder.m_171558_().m_171514_(64, 880).m_171481_(-8.0F, -4.0F, -0.5F, 16.0F, 8.0F, 1.0F), PartPose.f_171404_);
      r.m_171599_("pendant_f", CubeListBuilder.m_171558_().m_171514_(0, v(5)).m_171481_(-0.5F, -0.5F, -16.0F, 1.0F, 1.0F, 16.0F), PartPose.f_171404_);
      r.m_171599_("pendant_b", CubeListBuilder.m_171558_().m_171514_(0, v(5)).m_171481_(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 16.0F), PartPose.f_171404_);
      r.m_171599_("trolley", CubeListBuilder.m_171558_().m_171514_(0, v(1)).m_171481_(-7.0F, -4.0F, -7.0F, 14.0F, 5.0F, 14.0F), PartPose.f_171404_);
      r.m_171599_("rope", CubeListBuilder.m_171558_().m_171514_(0, v(5)).m_171481_(-0.5F, 0.0F, -0.5F, 1.0F, 16.0F, 1.0F), PartPose.f_171404_);
      r.m_171599_("hook", CubeListBuilder.m_171558_().m_171514_(0, v(1)).m_171481_(-4.0F, -6.0F, -4.0F, 8.0F, 6.0F, 8.0F), PartPose.f_171404_);
      r.m_171599_("bar_x", CubeListBuilder.m_171558_().m_171514_(0, v(8)).m_171481_(-8.0F, -1.0F, -1.0F, 16.0F, 2.0F, 2.0F), PartPose.f_171404_);
      r.m_171599_("bar_z", CubeListBuilder.m_171558_().m_171514_(0, v(8)).m_171481_(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 16.0F), PartPose.f_171404_);
      r.m_171599_("plate_x", CubeListBuilder.m_171558_().m_171514_(0, v(5)).m_171481_(-8.0F, 0.0F, -0.5F, 16.0F, 16.0F, 1.0F), PartPose.f_171404_);
      r.m_171599_("plate_z", CubeListBuilder.m_171558_().m_171514_(0, v(5)).m_171481_(-0.5F, 0.0F, -8.0F, 1.0F, 16.0F, 16.0F), PartPose.f_171404_);
      return LayerDefinition.m_171565_(mesh, 384, 912);
   }
}
