package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.HelicopterEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class HelicopterRotorSound extends AbstractTickableSoundInstance {
   private final HelicopterEntity helicopter;
   private boolean finished;

   public HelicopterRotorSound(HelicopterEntity helicopter) {
      super((SoundEvent)ModSounds.HELICOPTER_ROTOR.get(), SoundSource.NEUTRAL, RandomSource.m_216327_());
      this.helicopter = helicopter;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.1F;
      this.f_119574_ = 0.6F;
      this.updatePosition();
   }

   public void m_7788_() {
      float rpm = this.helicopter.getRpm();
      boolean spooledDown = !this.helicopter.m_20160_() && rpm < 0.02F;
      if (!this.helicopter.m_213877_() && !spooledDown) {
         this.updatePosition();
         float effort = Mth.m_14036_(this.helicopter.getVisualSpeed() / 0.833F + Math.abs(this.helicopter.getVisualClimb()) / 0.25F * 0.5F, 0.0F, 1.0F);
         this.f_119574_ = Mth.m_14036_(0.55F + 0.45F * rpm + 0.12F * effort, 0.5F, 2.0F);
         float rpmForVolume = this.helicopter.m_20160_() ? Math.max(rpm, 0.12F) : rpm;
         this.f_119573_ = Mth.m_14036_(rpmForVolume * (1.5F + 0.4F * effort), 0.0F, 2.0F);
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.f_119575_ = this.helicopter.m_20185_();
      this.f_119576_ = this.helicopter.m_20186_() + 1.5;
      this.f_119577_ = this.helicopter.m_20189_();
   }
}
