package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.RcCarEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class RcCarMotorSound extends AbstractTickableSoundInstance {
   private final RcCarEntity car;
   private boolean finished;
   private float smoothPitch = 0.7F;

   public RcCarMotorSound(RcCarEntity car) {
      super((SoundEvent)ModSounds.RC_CAR_MOTOR.get(), SoundSource.PLAYERS, RandomSource.m_216327_());
      this.car = car;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.35F;
      this.f_119574_ = this.smoothPitch;
      this.updatePosition();
   }

   public void m_7788_() {
      if (!this.car.m_213877_() && this.car.isPiloted()) {
         this.updatePosition();
         float fraction = Mth.m_14036_(Math.abs(this.car.getVisualSpeed()) / 0.45F, 0.0F, 1.0F);
         float target = 0.7F + 1.1F * fraction;
         this.smoothPitch = this.smoothPitch + (target - this.smoothPitch) * 0.3F;
         this.f_119574_ = Mth.m_14036_(this.smoothPitch, 0.5F, 2.0F);
         this.f_119573_ = 0.3F + 0.45F * fraction;
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.f_119575_ = this.car.m_20185_();
      this.f_119576_ = this.car.m_20186_();
      this.f_119577_ = this.car.m_20189_();
   }
}
