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
      double cx = pos.f_82479_ - sin * s.front();
      double cz = pos.f_82481_ + cos * s.front();
      return new AABB(cx - ex, pos.f_82480_, cz - ez, cx + ex, pos.f_82480_ + s.height(), cz + ez);
   }

   public static void refresh(Entity e, VehicleHull.Spec s) {
      e.m_20011_(box(e.m_20182_(), e.m_146908_(), s));
   }

   public static void fixPosition(Entity e, VehicleHull.Spec s) {
      AABB b = e.m_20191_();
      double yaw = Math.toRadians(e.m_146908_());
      double cx = (b.f_82288_ + b.f_82291_) * 0.5;
      double cz = (b.f_82290_ + b.f_82293_) * 0.5;
      boolean centered = Math.abs(cx - e.m_20185_()) < 1.0E-7 && Math.abs(cz - e.m_20189_()) < 1.0E-7;
      if (!centered) {
         e.m_20343_(cx + Math.sin(yaw) * s.front(), b.f_82289_, cz - Math.cos(yaw) * s.front());
      }

      refresh(e, s);
   }

   public record Spec(double width, double length, double front, double height) {
   }
}
