package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.DroneEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class DroneMotorSound extends AbstractTickableSoundInstance {
   private final DroneEntity drone;
   private boolean finished;

   public DroneMotorSound(DroneEntity drone) {
      super((SoundEvent)ModSounds.DRONE_MOTOR.get(), SoundSource.PLAYERS, RandomSource.m_216327_());
      this.drone = drone;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.68F;
      this.f_119574_ = 1.0F;
      this.updatePosition();
   }

   public void m_7788_() {
      if (!this.drone.m_213877_() && this.drone.isPiloted()) {
         this.updatePosition();
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.f_119575_ = this.drone.m_20185_();
      this.f_119576_ = this.drone.m_20186_();
      this.f_119577_ = this.drone.m_20189_();
   }
}
