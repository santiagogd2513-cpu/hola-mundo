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
      super((SoundEvent)ModSounds.HELICOPTER_ROTOR.get(), SoundSource.NEUTRAL, RandomSource.create());
      this.helicopter = helicopter;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.1F;
      this.pitch = 0.6F;
      this.updatePosition();
   }

   public void tick() {
      float rpm = this.helicopter.getRpm();
      boolean spooledDown = !this.helicopter.isVehicle() && rpm < 0.02F;
      if (!this.helicopter.isRemoved() && !spooledDown) {
         this.updatePosition();
         float effort = Mth.clamp(this.helicopter.getVisualSpeed() / 0.833F + Math.abs(this.helicopter.getVisualClimb()) / 0.25F * 0.5F, 0.0F, 1.0F);
         this.pitch = Mth.clamp(0.55F + 0.45F * rpm + 0.12F * effort, 0.5F, 2.0F);
         float rpmForVolume = this.helicopter.isVehicle() ? Math.max(rpm, 0.12F) : rpm;
         this.volume = Mth.clamp(rpmForVolume * (1.5F + 0.4F * effort), 0.0F, 2.0F);
      } else {
         this.finished = true;
         this.stop();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.x = this.helicopter.getX();
      this.y = this.helicopter.getY() + 1.5;
      this.z = this.helicopter.getZ();
   }
}
