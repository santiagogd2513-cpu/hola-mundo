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
      super((SoundEvent)ModSounds.AIRLINER_ENGINE.get(), SoundSource.NEUTRAL, RandomSource.create());
      this.airliner = airliner;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.1F;
      this.pitch = 0.6F;
      this.updatePosition();
   }

   public void tick() {
      float rpm = this.airliner.getRpm();
      Minecraft minecraft = Minecraft.getInstance();
      boolean gone = this.airliner.isRemoved()
         || !this.airliner.isAlive()
         || minecraft.level == null
         || minecraft.level.getEntity(this.airliner.getId()) != this.airliner;
      boolean spooledDown = !this.airliner.isVehicle() && rpm < 0.02F;
      if (!gone && !spooledDown) {
         this.updatePosition();
         float effort = Mth.clamp(this.airliner.getVisualSpeed() / 9.0F + Math.abs(this.airliner.getVisualClimb()) / 0.55F * 0.2F, 0.0F, 1.0F);
         this.pitch = Mth.clamp(0.55F + 0.4F * rpm + 0.35F * effort, 0.5F, 2.0F);
         float rpmForVolume = this.airliner.isVehicle() ? Math.max(rpm, 0.12F) : rpm;
         float legacyVolume = Mth.clamp(rpmForVolume * (0.9F + 2.0F * effort), 0.0F, 3.0F);
         if (SoundPhysics.isReady()) {
            this.loudness = Math.min(legacyVolume, 1.0F);
            this.volume = Math.max(1.0F, ((Integer)ModClientConfig.AIRCRAFT_RANGE.get()).intValue() / 16.0F);
         } else {
            this.loudness = 1.0F;
            this.volume = legacyVolume;
         }
      } else {
         this.finished = true;
         this.stop();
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
      this.x = this.airliner.getX();
      this.y = this.airliner.getY() + 3.0;
      this.z = this.airliner.getZ();
   }
}
