package com.example.beautifuldecor.client;

import com.example.beautifuldecor.entity.TrainCarEntity;
import com.example.beautifuldecor.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class TrainWheelSound extends AbstractTickableSoundInstance {
   private final TrainCarEntity car;
   private final TrainWheelSound.Mode mode;
   private int idle;

   public TrainWheelSound(TrainCarEntity car, TrainWheelSound.Mode mode) {
      super(eventFor(car, mode), SoundSource.NEUTRAL, RandomSource.create());
      this.car = car;
      this.mode = mode;
      this.looping = true;
      this.delay = 0;
      this.volume = 0.01F;
      this.pitch = 1.0F;
      this.follow();
   }

   private static SoundEvent eventFor(TrainCarEntity car, TrainWheelSound.Mode mode) {
      boolean metro = car.variant().isMetro();
      if (mode == TrainWheelSound.Mode.EMERGENCY) {
         return (SoundEvent)ModSounds.TRAIN_EMERGENCY.get();
      } else if (mode == TrainWheelSound.Mode.BRAKE) {
         return metro ? (SoundEvent)ModSounds.TRAIN_BRAKE_METRO.get() : (SoundEvent)ModSounds.TRAIN_BRAKE_SQUEAL.get();
      } else if (metro) {
         return (SoundEvent)ModSounds.TRAIN_ROLL_METRO.get();
      } else if (car.variant().isSteam()) {
         return (SoundEvent)ModSounds.TRAIN_ROLL_STEAM.get();
      } else {
         return car.variant().isCoach() ? (SoundEvent)ModSounds.TRAIN_ROLL_PASSENGER.get() : (SoundEvent)ModSounds.TRAIN_ROLL_FREIGHT.get();
      }
   }

   private float ref() {
      TrainCarEntity.Variant v = this.car.variant();
      if (v.isMetro()) {
         return 0.9F;
      } else if (v.isSteam()) {
         return 0.345F;
      } else {
         return v.isCoach() ? 0.83F : 0.69F;
      }
   }

   public void tick() {
      if (this.car.isRemoved()) {
         this.stop();
      } else {
         float speed = Math.abs(this.car.visualSpeed());
         int state = this.car.brakeState();
         boolean metro = this.car.variant().isMetro();
         float targetVol;
         switch (this.mode) {
            case ROLL:
               targetVol = speed < 0.02F ? 0.0F : Mth.clamp(0.25F + speed * 1.1F, 0.0F, 1.0F);
               this.pitch = Mth.clamp(speed / this.ref(), 0.5F, 2.0F);
               break;
            case BRAKE:
               targetVol = state == 1 && speed > 0.04F ? Mth.clamp(speed * 1.6F, 0.15F, 1.0F) * (metro ? 0.25F : 1.0F) : 0.0F;
               this.pitch = Mth.clamp(0.8F + speed * 0.6F, 0.7F, 1.3F);
               break;
            default:
               targetVol = state == 2 && speed > 0.03F ? (metro ? 0.5F : 1.0F) : 0.0F;
               this.pitch = metro ? 1.25F : Mth.clamp(0.85F + speed * 0.4F, 0.8F, 1.2F);
         }

         this.volume = this.volume + (targetVol - this.volume) * 0.25F;
         if (this.volume < 0.01F) {
            this.volume = 1.0E-4F;
            if (++this.idle > 40) {
               this.stop();
               this.car.soundDone(this.mode.ordinal());
               return;
            }
         } else {
            this.idle = 0;
         }

         this.follow();
      }
   }

   private void follow() {
      this.x = this.car.getX();
      this.y = this.car.getY() + 0.5;
      this.z = this.car.getZ();
   }

   public static enum Mode {
      ROLL,
      BRAKE,
      EMERGENCY;
   }
}
