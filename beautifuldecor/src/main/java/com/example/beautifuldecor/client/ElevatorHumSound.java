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
      super((SoundEvent)ModSounds.ELEVATOR_HUM.get(), SoundSource.BLOCKS, RandomSource.create());
      this.cabin = cabin;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.5F;
      this.pitch = 0.85F;
      this.updatePosition();
   }

   public void tick() {
      if (!this.cabin.isRemoved() && !this.cabin.isLanded()) {
         this.updatePosition();
         float fraction = this.cabin.getSpeedFraction();
         this.pitch = 0.8F + 0.35F * fraction;
         this.volume = 0.35F + 0.65F * fraction;
      } else {
         this.stop();
      }
   }

   private void updatePosition() {
      this.x = this.cabin.getX();
      this.y = this.cabin.getY() + 1.5;
      this.z = this.cabin.getZ();
   }
}
