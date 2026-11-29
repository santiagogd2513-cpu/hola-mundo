package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.VehicleEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class VehicleEngineSound extends AbstractTickableSoundInstance {
   private final VehicleEntity vehicle;
   private final float[] gears;
   private final float pitchLow;
   private final float pitchHigh;
   private boolean finished;
   private float smoothPitch;
   private static final int SHIFT_TICKS = 7;
   private int lastGear = -1;
   private int shiftTicks;
   private float blip;

   public VehicleEngineSound(VehicleEntity vehicle, SoundEvent loop) {
      super(loop, SoundSource.NEUTRAL, RandomSource.m_216327_());
      this.vehicle = vehicle;
      float[] fractions = vehicle.getGearFractions();
      this.gears = new float[fractions.length];

      for (int i = 0; i < fractions.length; i++) {
         this.gears[i] = fractions[i] * vehicle.getMaxSpeed();
      }

      this.gears[this.gears.length - 1] = this.gears[this.gears.length - 1] + 0.01F;
      this.pitchLow = vehicle.getSpec().pitchLow();
      this.pitchHigh = vehicle.getSpec().pitchHigh();
      this.smoothPitch = this.pitchLow;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.7F;
      this.f_119574_ = this.pitchLow;
      this.updatePosition();
   }

   public void m_7788_() {
      if (!this.vehicle.m_213877_() && this.vehicle.m_20160_()) {
         this.updatePosition();
         float speed = Math.abs(this.vehicle.getVisualSpeed());
         int gear = 0;

         while (gear < this.gears.length - 2 && speed >= this.gears[gear + 1]) {
            gear++;
         }

         float t = Mth.m_14036_((speed - this.gears[gear]) / (this.gears[gear + 1] - this.gears[gear]), 0.0F, 1.0F);
         float rev = gear == 0 ? t : 0.4F + 0.6F * t;
         if (this.lastGear >= 0 && gear > this.lastGear) {
            this.shiftTicks = 7;
            this.blip = 0.0F;
         } else if (this.lastGear >= 0 && gear < this.lastGear) {
            this.blip = 0.22F;
            this.shiftTicks = 0;
         }

         this.lastGear = gear;
         float cut = 0.0F;
         if (this.shiftTicks > 0) {
            this.shiftTicks--;
            cut = 0.28F * Mth.m_14031_(3.1415927F * (this.shiftTicks / 7.0F));
         }

         this.blip *= 0.85F;
         rev = Mth.m_14036_(rev - cut + this.blip, 0.0F, 1.0F);
         float target = this.pitchLow + (this.pitchHigh - this.pitchLow) * (float)Math.pow(rev, 0.85);
         float follow = target > this.smoothPitch ? 0.22F : 0.4F;
         this.smoothPitch = this.smoothPitch + (target - this.smoothPitch) * follow;
         this.f_119574_ = Mth.m_14036_(this.smoothPitch, 0.5F, 2.0F);
         this.f_119573_ = (0.6F + 0.4F * Mth.m_14036_(speed / this.vehicle.getMaxSpeed(), 0.0F, 1.0F)) * (1.0F - 0.35F * (cut / 0.28F));
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.f_119575_ = this.vehicle.m_20185_();
      this.f_119576_ = this.vehicle.m_20186_();
      this.f_119577_ = this.vehicle.m_20189_();
   }
}
