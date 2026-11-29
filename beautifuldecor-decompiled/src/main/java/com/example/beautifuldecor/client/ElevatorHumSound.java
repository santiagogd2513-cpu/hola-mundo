package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.ElevatorCabinEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class ElevatorHumSound extends AbstractTickableSoundInstance {
   private final ElevatorCabinEntity cabin;

   public ElevatorHumSound(ElevatorCabinEntity cabin) {
      super((SoundEvent)ModSounds.ELEVATOR_HUM.get(), SoundSource.BLOCKS, RandomSource.m_216327_());
      this.cabin = cabin;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.5F;
      this.f_119574_ = 0.85F;
      this.updatePosition();
   }

   public void m_7788_() {
      if (!this.cabin.m_213877_() && !this.cabin.isLanded()) {
         this.updatePosition();
         float fraction = this.cabin.getSpeedFraction();
         this.f_119574_ = 0.8F + 0.35F * fraction;
         this.f_119573_ = 0.35F + 0.65F * fraction;
      } else {
         this.m_119609_();
      }
   }

   private void updatePosition() {
      this.f_119575_ = this.cabin.m_20185_();
      this.f_119576_ = this.cabin.m_20186_() + 1.5;
      this.f_119577_ = this.cabin.m_20189_();
   }
}
