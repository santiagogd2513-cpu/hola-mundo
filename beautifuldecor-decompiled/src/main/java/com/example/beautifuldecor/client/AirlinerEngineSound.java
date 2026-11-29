package com.example.beautifuldecor.client;

import com.example.beautifuldecor.config.ModClientConfig;
import com.example.beautifuldecor.entity.AirlinerEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class AirlinerEngineSound extends AbstractTickableSoundInstance implements BdLoudSound {
   private float loudness = 0.1F;
   private final AirlinerEntity airliner;
   private boolean finished;

   public AirlinerEngineSound(AirlinerEntity airliner) {
      super((SoundEvent)ModSounds.AIRLINER_ENGINE.get(), SoundSource.NEUTRAL, RandomSource.m_216327_());
      this.airliner = airliner;
      this.f_119578_ = true;
      this.f_119579_ = 0;
      this.f_119573_ = 0.1F;
      this.f_119574_ = 0.6F;
      this.updatePosition();
   }

   public void m_7788_() {
      float rpm = this.airliner.getRpm();
      Minecraft minecraft = Minecraft.m_91087_();
      boolean gone = this.airliner.m_213877_()
         || !this.airliner.m_6084_()
         || minecraft.f_91073_ == null
         || minecraft.f_91073_.m_6815_(this.airliner.m_19879_()) != this.airliner;
      boolean spooledDown = !this.airliner.m_20160_() && rpm < 0.02F;
      if (!gone && !spooledDown) {
         this.updatePosition();
         float effort = Mth.m_14036_(this.airliner.getVisualSpeed() / 9.0F + Math.abs(this.airliner.getVisualClimb()) / 0.55F * 0.2F, 0.0F, 1.0F);
         this.f_119574_ = Mth.m_14036_(0.55F + 0.4F * rpm + 0.35F * effort, 0.5F, 2.0F);
         float rpmForVolume = this.airliner.m_20160_() ? Math.max(rpm, 0.12F) : rpm;
         float legacyVolume = Mth.m_14036_(rpmForVolume * (0.9F + 2.0F * effort), 0.0F, 3.0F);
         if (SoundPhysics.isReady()) {
            this.loudness = Math.min(legacyVolume, 1.0F);
            this.f_119573_ = Math.max(1.0F, ((Integer)ModClientConfig.AIRCRAFT_RANGE.get()).intValue() / 16.0F);
         } else {
            this.loudness = 1.0F;
            this.f_119573_ = legacyVolume;
         }
      } else {
         this.finished = true;
         this.m_119609_();
      }
   }

   @Override
   public float bdLoudness() {
      return this.loudness;
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.f_119575_ = this.airliner.m_20185_();
      this.f_119576_ = this.airliner.m_20186_() + 3.0;
      this.f_119577_ = this.airliner.m_20189_();
   }
}
