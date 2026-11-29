package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.SkinnableVehicle;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

public class VehicleSirenSound extends AbstractTickableSoundInstance {
   private final Entity vehicle;
   private final SkinnableVehicle skinnable;
   private boolean finished;

   public VehicleSirenSound(Entity vehicle, SkinnableVehicle skinnable) {
      super((SoundEvent)ModSounds.VEHICLE_SIREN.get(), SoundSource.NEUTRAL, RandomSource.m_216327_());
      this.vehicle = vehicle;
      this.skinnable = skinnable;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 1.0F;
      this.f_119574_ = 1.0F;
      this.follow();
   }

   public void m_7788_() {
      if (!this.vehicle.m_213877_() && this.skinnable.isSirenOn()) {
         this.follow();
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void follow() {
      this.f_119575_ = this.vehicle.m_20185_();
      this.f_119576_ = this.vehicle.m_20186_();
      this.f_119577_ = this.vehicle.m_20189_();
   }
}
