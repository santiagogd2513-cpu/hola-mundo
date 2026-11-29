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
      super((SoundEvent)ModSounds.RC_CAR_MOTOR.get(), SoundSource.PLAYERS, RandomSource.create());
      this.car = car;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.35F;
      this.pitch = this.smoothPitch;
      this.updatePosition();
   }

   public void tick() {
      if (!this.car.isRemoved() && this.car.isPiloted()) {
         this.updatePosition();
         float fraction = Mth.clamp(Math.abs(this.car.getVisualSpeed()) / 0.45F, 0.0F, 1.0F);
         float target = 0.7F + 1.1F * fraction;
         this.smoothPitch = this.smoothPitch + (target - this.smoothPitch) * 0.3F;
         this.pitch = Mth.clamp(this.smoothPitch, 0.5F, 2.0F);
         this.volume = 0.3F + 0.45F * fraction;
      } else {
         this.finished = true;
         this.stop();
      }
   }

   public boolean isFinished() {
      return this.finished;
   }

   private void updatePosition() {
      this.x = this.car.getX();
      this.y = this.car.getY();
      this.z = this.car.getZ();
   }
}
