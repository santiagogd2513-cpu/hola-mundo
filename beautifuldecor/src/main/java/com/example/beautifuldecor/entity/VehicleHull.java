package com.example.beautifuldecor.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VehicleHull {
   private VehicleHull() {
   }

   public static AABB box(Vec3 pos, float yawDeg, VehicleHull.Spec s) {
      double yaw = Math.toRadians(yawDeg);
      double sin = Math.sin(yaw);
      double cos = Math.cos(yaw);
      double k = 1.0 - 0.07 * Math.abs(Math.sin(2.0 * yaw));
      double ex = (Math.abs(sin) * s.length() + Math.abs(cos) * s.width()) * 0.5 * k;
      double ez = (Math.abs(cos) * s.length() + Math.abs(sin) * s.width()) * 0.5 * k;
      double cx = pos.x - sin * s.front();
      double cz = pos.z + cos * s.front();
      return new AABB(cx - ex, pos.y, cz - ez, cx + ex, pos.y + s.height(), cz + ez);
   }

   public static void refresh(Entity e, VehicleHull.Spec s) {
      e.setBoundingBox(box(e.position(), e.getYRot(), s));
   }

   public static void fixPosition(Entity e, VehicleHull.Spec s) {
      AABB b = e.getBoundingBox();
      double yaw = Math.toRadians(e.getYRot());
      double cx = (b.minX + b.maxX) * 0.5;
      double cz = (b.minZ + b.maxZ) * 0.5;
      boolean centered = Math.abs(cx - e.getX()) < 1.0E-7 && Math.abs(cz - e.getZ()) < 1.0E-7;
      if (!centered) {
         e.setPosRaw(cx + Math.sin(yaw) * s.front(), b.minY, cz - Math.cos(yaw) * s.front());
      }

      refresh(e, s);
   }

   public record Spec(double width, double length, double front, double height) {
   }
}
