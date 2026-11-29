package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VehicleEntity;
import com.example.beautifuldecor.entity.VehicleHull;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class VehicleRollRender {
   private VehicleRollRender() {
   }

   public static void pitch(PoseStack poseStack, VehicleEntity vehicle, float partialTick) {
      float pitch = vehicle.getAirPitch(partialTick);
      if (!(Math.abs(pitch) < 0.05F)) {
         double px = vehicle.getPivotX(partialTick);
         double py = vehicle.getPivotY(partialTick);
         poseStack.m_85837_(0.0, py, -px);
         poseStack.m_252781_(Axis.f_252529_.m_252977_(pitch));
         poseStack.m_85837_(0.0, -py, px);
      }
   }

   public static void apply(PoseStack poseStack, VehicleEntity vehicle, float partialTick) {
      float lean = vehicle.getLean(partialTick);
      if (lean != 0.0F) {
         poseStack.m_252781_(Axis.f_252403_.m_252977_(lean));
      }

      float roll = vehicle.getRollOver(partialTick);
      if (Math.abs(roll) > 0.1F) {
         VehicleHull.Spec h = vehicle.baseHull();
         double height = h != null ? h.height() : 2.0;
         double width = h != null ? h.width() : 2.0;
         float a = Math.abs(roll);
         float f = a <= 90.0F ? a / 90.0F : Math.max(0.0F, (180.0F - a) / 90.0F);
         poseStack.m_85837_(0.0, -(height - width) * 0.5 * f, 0.0);
         poseStack.m_85837_(0.0, height * 0.5, 0.0);
         poseStack.m_252781_(Axis.f_252403_.m_252977_(roll));
         poseStack.m_85837_(0.0, -height * 0.5, 0.0);
      }
   }
}
